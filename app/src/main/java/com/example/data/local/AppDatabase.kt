package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room Database definition with monthly income, daily expenses, user-managed categories,
 * and category services (subcategories).
 */
@Database(
    entities = [
        ExpenseEntity::class,
        MonthlyIncomeEntity::class,
        CategoryEntity::class,
        SubcategoryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun expenseDao(): ExpenseDao
    abstract fun monthlyIncomeDao(): MonthlyIncomeDao
    abstract fun categoryDao(): CategoryDao
    abstract fun subcategoryDao(): SubcategoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val DEFAULT_CATEGORIES = listOf(
            CategoryEntity(name = "Food & Meal", colorHex = 0xFFF2B8B5, iconKey = "restaurant", sortOrder = 0),
            CategoryEntity(name = "Rent & Housing", colorHex = 0xFFD0BCFF, iconKey = "home", sortOrder = 1),
            CategoryEntity(name = "Bills & Wifi", colorHex = 0xFFB6C4FF, iconKey = "receipt", sortOrder = 2),
            CategoryEntity(name = "Groceries", colorHex = 0xFFA8DAB5, iconKey = "shopping_bag", sortOrder = 3),
            CategoryEntity(name = "Transport", colorHex = 0xFFFDD663, iconKey = "directions_car", sortOrder = 4),
            CategoryEntity(name = "Personal", colorHex = 0xFFF8BBD0, iconKey = "person", sortOrder = 5),
            CategoryEntity(name = "Other", colorHex = 0xFFCAC4D0, iconKey = "category", sortOrder = 6)
        )

        val DEFAULT_SERVICES_BY_CATEGORY: Map<String, List<String>> = mapOf(
            "Food & Meal" to listOf("Breakfast", "Lunch", "Dinner", "Tea & Snacks"),
            "Rent & Housing" to listOf("House Rent", "Store Rent", "Service Charge"),
            "Bills & Wifi" to listOf("Wifi Bill", "Electricity Bill", "Gas Bill", "Mobile Recharge"),
            "Groceries" to listOf("Vegetables & Fruits", "Fish & Meat", "Rice & Oil"),
            "Transport" to listOf("Bus Fare", "Rickshaw / CNG", "Fuel"),
            "Personal" to listOf("Medicine", "Salon & Care", "Shopping"),
            "Other" to listOf("Home Sent", "Miscellaneous")
        )

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subcategories` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_subcategories_categoryId` ON `subcategories` (`categoryId`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expenses_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `taka` INTEGER NOT NULL,
                        `comment` TEXT NOT NULL,
                        `isPaid` INTEGER NOT NULL,
                        `dateKey` INTEGER NOT NULL,
                        `yearMonth` INTEGER NOT NULL,
                        `categoryId` INTEGER,
                        `subcategoryId` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`subcategoryId`) REFERENCES `subcategories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `expenses_new` (`id`, `name`, `taka`, `comment`, `isPaid`, `dateKey`, `yearMonth`, `categoryId`, `subcategoryId`, `createdAt`)
                    SELECT `id`, `name`, `taka`, `comment`, `isPaid`, `dateKey`, `yearMonth`, `categoryId`, NULL, `createdAt` FROM `expenses`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `expenses`")
                db.execSQL("ALTER TABLE `expenses_new` RENAME TO `expenses`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_yearMonth` ON `expenses` (`yearMonth`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_dateKey` ON `expenses` (`dateKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_categoryId` ON `expenses` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_subcategoryId` ON `expenses` (`subcategoryId`)")

                seedStarterServicesForExistingCategories(db)
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "expense_tracker_v2.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private fun seedStarterCategoriesAndServices(db: SupportSQLiteDatabase) {
            DEFAULT_CATEGORIES.forEach { category ->
                db.execSQL(
                    "INSERT INTO categories (name, colorHex, iconKey, isActive, sortOrder) VALUES (?, ?, ?, ?, ?)",
                    arrayOf<Any?>(
                        category.name,
                        category.colorHex,
                        category.iconKey,
                        if (category.isActive) 1 else 0,
                        category.sortOrder
                    )
                )
            }
            seedStarterServicesForExistingCategories(db)
        }

        private fun seedStarterServicesForExistingCategories(db: SupportSQLiteDatabase) {
            DEFAULT_SERVICES_BY_CATEGORY.forEach { (categoryName, services) ->
                val cursor = db.query(
                    "SELECT id FROM categories WHERE name = ? LIMIT 1",
                    arrayOf<Any>(categoryName)
                )
                var categoryId: Long? = null
                cursor.use {
                    if (it.moveToFirst()) {
                        categoryId = it.getLong(0)
                    }
                }
                val resolvedId = categoryId ?: return@forEach
                services.forEachIndexed { index, serviceName ->
                    db.execSQL(
                        "INSERT INTO subcategories (categoryId, name, isActive, sortOrder) VALUES (?, ?, ?, ?)",
                        arrayOf<Any?>(resolvedId, serviceName, 1, index)
                    )
                }
            }
        }
    }

    private class DatabaseCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            seedStarterCategoriesAndServices(db)
        }

        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
            super.onDestructiveMigration(db)
            seedStarterCategoriesAndServices(db)
        }
    }
}
