package com.sarthak.modelstash.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Every database query the app uses. Room generates the implementation.
 * Methods returning LiveData run in the background automatically and
 * re-emit whenever the table changes; the others must be called off the
 * main thread (ModelRepository takes care of that).
 */
@Dao
public interface ModelDao {

    @Insert
    long insert(ModelKit model);

    /** Bulk insert for the CSV import. */
    @Insert
    List<Long> insertAll(List<ModelKit> models);

    @Update
    void update(ModelKit model);

    @Delete
    void delete(ModelKit model);

    // --- Models you own (wishlist = 0) ---

    @Query("SELECT * FROM models WHERE wishlist = 0 ORDER BY created_at DESC LIMIT :limit")
    LiveData<List<ModelKit>> getRecent(int limit);

    /** The newest kits at one build stage, for the dashboard's "On the bench" row. */
    @Query("SELECT * FROM models WHERE wishlist = 0 AND build_status = :status "
            + "ORDER BY created_at DESC LIMIT :limit")
    LiveData<List<ModelKit>> getRecentWithStatus(int status, int limit);

    @Query("SELECT COUNT(*) FROM models WHERE wishlist = 0")
    LiveData<Integer> count();

    @Query("SELECT * FROM models WHERE wishlist = 0 ORDER BY name COLLATE NOCASE")
    LiveData<List<ModelKit>> getAll();

    // --- Everything at once (backup, duplicate check, bulk actions) ---

    /** Every kit, owned and wishlist. */
    @Query("SELECT * FROM models ORDER BY id")
    List<ModelKit> getAllNow();

    /** Every photo row, grouped by kit, in order. */
    @Query("SELECT * FROM model_photos ORDER BY model_id, position")
    List<ModelPhoto> getAllPhotosNow();

    @Query("SELECT * FROM models WHERE id IN (:ids)")
    List<ModelKit> getByIds(List<Long> ids);

    @Query("SELECT * FROM model_photos WHERE model_id IN (:ids) ORDER BY model_id, position")
    List<ModelPhoto> getPhotosFor(List<Long> ids);

    /**
     * One kit's build stage and diary dates together (see BuildDiary). Wishlist kits
     * are left alone: they have no stage. Null dates are stored as "not set".
     */
    @Query("UPDATE models SET build_status = :status, build_started = :started, "
            + "build_finished = :finished WHERE wishlist = 0 AND id = :id")
    int setBuild(long id, int status, Long started, Long finished);

    /** Bulk "bought them": wishlist kits become owned, starting at Unbuilt with no diary dates. */
    @Query("UPDATE models SET wishlist = 0, build_status = 0, build_started = NULL, "
            + "build_finished = NULL WHERE wishlist = 1 AND id IN (:ids)")
    int moveToStash(List<Long> ids);

    @Query("DELETE FROM model_photos WHERE model_id IN (:ids)")
    void deletePhotosFor(List<Long> ids);

    @Query("DELETE FROM models WHERE id IN (:ids)")
    void deleteByIds(List<Long> ids);

    @Query("DELETE FROM model_photos")
    void deleteAllPhotos();

    @Query("DELETE FROM models")
    void deleteAllModels();

    /** Every photo file the database points at (photo rows and covers). */
    @Query("SELECT path FROM model_photos UNION SELECT photo_path FROM models WHERE photo_path IS NOT NULL")
    List<String> allReferencedPhotoPaths();

    // --- Models you want (wishlist = 1) ---

    @Query("SELECT * FROM models WHERE wishlist = 1 ORDER BY created_at DESC")
    LiveData<List<ModelKit>> getWishlist();

    @Query("SELECT COUNT(*) FROM models WHERE wishlist = 1")
    LiveData<Integer> wishlistCount();

    // --- Photos (model_photos), in the order you arranged them ---

    @Query("SELECT * FROM model_photos WHERE model_id = :modelId ORDER BY position")
    LiveData<List<ModelPhoto>> observePhotos(long modelId);

    @Query("SELECT * FROM model_photos WHERE model_id = :modelId ORDER BY position")
    List<ModelPhoto> getPhotos(long modelId);

    @Insert
    void insertPhotos(List<ModelPhoto> photos);

    @Query("DELETE FROM model_photos WHERE model_id = :modelId")
    void deletePhotos(long modelId);

    // --- One model ---

    @Query("SELECT * FROM models WHERE id = :id")
    LiveData<ModelKit> observeById(long id);

    @Query("SELECT * FROM models WHERE id = :id")
    ModelKit getById(long id);
}
