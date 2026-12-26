package com.alisa.mealplan.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// ---------- Entities ----------

@Entity(tableName = "recipes")
data class Recipe(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val kcal: Double,
    val protein: Double,
    val fat: Double,
    val carbs: Double,
    val saltG: Double,
    val weight: Int,
    val unit: String,
    val ingredients: String,
    val steps: String
)

/** Пользовательская замена блюда или размера порции на конкретный приём. */
@Entity(tableName = "overrides")
data class MealOverride(
    @PrimaryKey val key: String,          // "$date|$time"
    val dish: String,
    val weight: Int,
    val recipeId: Long?                   // заменили на свой рецепт
)

@Entity(tableName = "meal_marks")
data class MealMark(
    @PrimaryKey val key: String,          // "$date|$time"
    val eaten: Boolean
)

@Entity(tableName = "water_log")
data class WaterEntry(
    @PrimaryKey val date: String,
    val cups: Int                         // стакан = 200 мл
)

// ---------- DAO ----------

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY name")
    suspend fun all(): List<Recipe>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun byId(id: Long): Recipe?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(recipe: Recipe): Long

    @Delete
    suspend fun delete(recipe: Recipe)
}

@Dao
interface OverrideDao {
    @Query("SELECT * FROM overrides")
    suspend fun all(): List<MealOverride>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(o: MealOverride)

    @Query("DELETE FROM overrides WHERE `key` = :key")
    suspend fun delete(key: String)
}

@Dao
interface MarkDao {
    @Query("SELECT * FROM meal_marks")
    suspend fun all(): List<MealMark>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(m: MealMark)
}

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_log")
    suspend fun all(): List<WaterEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(w: WaterEntry)
}

// ---------- Database ----------

@Database(
    entities = [Recipe::class, MealOverride::class, MealMark::class, WaterEntry::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun overrideDao(): OverrideDao
    abstract fun markDao(): MarkDao
    abstract fun waterDao(): WaterDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun init(context: Context) {
            if (instance == null) synchronized(this) {
                instance = Room.databaseBuilder(context, AppDatabase::class.java, "mealplan.db")
                    .fallbackToDestructiveMigration()
                    .build()
            }
        }

        fun db(): AppDatabase = instance!!
    }
}

// ---------- Пересчёт КБЖУ и соли от веса порции ----------

data class Nutrients(
    val kcal: Double,
    val protein: Double,
    val fat: Double,
    val carbs: Double,
    val saltG: Double
)

object Scaled {
    /** Базовое КБЖУ рецепта масштабируется линейно от веса порции. */
    fun nutrients(base: Nutrients, baseWeight: Int, portionWeight: Int): Nutrients {
        val scale = portionWeight.toFloat() / baseWeight.coerceAtLeast(1)
        return Nutrients(
            kcal = base.kcal * scale,
            protein = base.protein * scale,
            fat = base.fat * scale,
            carbs = base.carbs * scale,
            saltG = base.saltG * scale
        )
    }
}
