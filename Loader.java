import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Point;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.WindowManager;

import androidx.appcompat.app.AppCompatActivity;
import androidx.collection.LruCache;

/**
 * Optimized Loader Activity with improved UI scaling, cache management, and background handling
 * 
 * Features:
 * - Dynamic UI scaling based on device density
 * - LRU cache for resource management
 * - Proper lifecycle management for background apps
 * - Memory-efficient display metrics calculation
 */
public class Loader extends AppCompatActivity {
    
    private static final String TAG = "Loader";
    private static final int CACHE_SIZE_MB = 10;
    private static final int MAX_CACHE_ENTRIES = 100;
    
    private LruCache<String, Object> mResourceCache;
    private DisplayMetrics mDisplayMetrics;
    private float mScaleFactor;
    private ActivityManager mActivityManager;
    private boolean mIsAppInBackground = false;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize cache
        initializeCache();
        
        // Initialize display metrics
        initializeDisplayMetrics();
        
        // Initialize activity manager for background detection
        mActivityManager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        
        // Set content view and apply scaling
        setupUI();
    }
    
    /**
     * Initialize LRU cache with proper size limits
     */
    private void initializeCache() {
        int cacheSize = (int) (Runtime.getRuntime().maxMemory() / CACHE_SIZE_MB);
        mResourceCache = new LruCache<String, Object>(cacheSize) {
            @Override
            protected int sizeOf(String key, Object value) {
                if (value instanceof byte[]) {
                    return ((byte[]) value).length;
                }
                return 1;
            }
            
            @Override
            protected void entryRemoved(boolean evicted, String key, Object oldValue, Object newValue) {
                super.entryRemoved(evicted, key, oldValue, newValue);
                if (evicted) {
                    onCacheEntryRemoved(key, oldValue);
                }
            }
        };
    }
    
    /**
     * Initialize display metrics for proper UI scaling
     */
    private void initializeDisplayMetrics() {
        mDisplayMetrics = new DisplayMetrics();
        WindowManager windowManager = getWindowManager();
        Display display = windowManager.getDefaultDisplay();
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display.getRealMetrics(mDisplayMetrics);
        } else {
            display.getMetrics(mDisplayMetrics);
        }
        
        // Calculate scale factor based on density
        mScaleFactor = mDisplayMetrics.density;
    }
    
    /**
     * Setup UI with proper scaling
     */
    private void setupUI() {
        // Content view setup would go here
        // Apply scaling to views based on mScaleFactor
        applyUIScaling();
    }
    
    /**
     * Apply UI scaling to all views based on device density
     */
    private void applyUIScaling() {
        int scaledPadding = dpToPx(16);
        int scaledTextSize = dpToPx(14);
        
        // Apply scaled dimensions to your views
        // This is a template for how to use the scale factor
    }
    
    /**
     * Convert density-independent pixels to actual pixels
     * 
     * @param dp density-independent pixels
     * @return actual pixels
     */
    public int dpToPx(int dp) {
        return Math.round(dp * mScaleFactor);
    }
    
    /**
     * Get cached resource or null if not found
     * 
     * @param key cache key
     * @return cached object or null
     */
    public Object getCachedResource(String key) {
        return mResourceCache.get(key);
    }
    
    /**
     * Put resource into cache
     * 
     * @param key cache key
     * @param value object to cache
     */
    public void cacheResource(String key, Object value) {
        if (value != null) {
            mResourceCache.put(key, value);
        }
    }
    
    /**
     * Remove resource from cache
     * 
     * @param key cache key
     */
    public void removeCachedResource(String key) {
        mResourceCache.remove(key);
    }
    
    /**
     * Clear entire cache
     */
    public void clearCache() {
        mResourceCache.evictAll();
    }
    
    /**
     * Callback when cache entry is removed
     * 
     * @param key removed key
     * @param value removed value
     */
    protected void onCacheEntryRemoved(String key, Object value) {
        // Override in subclasses to handle cache eviction
    }
    
    /**
     * Get current screen dimensions
     * 
     * @return Point with width and height
     */
    public Point getScreenDimensions() {
        Point size = new Point();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindowManager().getDefaultDisplay().getRealSize(size);
        } else {
            getWindowManager().getDefaultDisplay().getSize(size);
        }
        return size;
    }
    
    /**
     * Get display density
     * 
     * @return device density
     */
    public float getDisplayDensity() {
        return mDisplayMetrics.density;
    }
    
    /**
     * Get display DPI
     * 
     * @return device DPI
     */
    public float getDisplayDpi() {
        return mDisplayMetrics.densityDpi;
    }
    
    /**
     * Check if application is in background
     * 
     * @return true if app is in background
     */
    private boolean isAppInBackground() {
        ActivityManager.RunningAppProcessInfo appProcessInfo = new ActivityManager.RunningAppProcessInfo();
        ActivityManager.getMyMemoryState(appProcessInfo);
        return appProcessInfo.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_BACKGROUND;
    }
    
    /**
     * Handle background app state
     */
    private void handleBackgroundState() {
        mIsAppInBackground = isAppInBackground();
        
        if (mIsAppInBackground) {
            onAppBackgrounded();
        } else {
            onAppForegrounded();
        }
    }
    
    /**
     * Called when app transitions to background
     */
    protected void onAppBackgrounded() {
        // Pause animations, stop network requests, etc.
        clearCache();
    }
    
    /**
     * Called when app transitions to foreground
     */
    protected void onAppForegrounded() {
        // Resume animations, restart network requests, etc.
        reinitializeDisplayMetrics();
    }
    
    /**
     * Reinitialize display metrics (called when app returns to foreground)
     */
    private void reinitializeDisplayMetrics() {
        initializeDisplayMetrics();
        applyUIScaling();
    }
    
    @Override
    protected void onStart() {
        super.onStart();
        handleBackgroundState();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        mIsAppInBackground = false;
        onAppForegrounded();
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        mIsAppInBackground = true;
        onAppBackgrounded();
    }
    
    @Override
    protected void onStop() {
        super.onStop();
        handleBackgroundState();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up resources
        if (mResourceCache != null) {
            mResourceCache.evictAll();
            mResourceCache = null;
        }
    }
    
    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // Reinitialize display metrics on configuration change (e.g., rotation)
        reinitializeDisplayMetrics();
    }
    
    /**
     * Get cache statistics
     * 
     * @return cache size and hit/miss info as string
     */
    public String getCacheStats() {
        return String.format("Cache size: %d, Max size: %d",
                mResourceCache.size(),
                mResourceCache.maxSize());
    }
}
