package com.sarthak.modelstash;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.sarthak.modelstash.ui.AccountActivity;
import com.sarthak.modelstash.ui.AddEditModelActivity;
import com.sarthak.modelstash.ui.CatalogueFragment;
import com.sarthak.modelstash.ui.DashboardFragment;
import com.sarthak.modelstash.ui.DataTaskViewModel;
import com.sarthak.modelstash.ui.DiaryFragment;
import com.sarthak.modelstash.ui.MainViewModel;
import com.sarthak.modelstash.ui.UndoDeleteSnackbar;
import com.sarthak.modelstash.ui.WishlistFragment;
import com.sarthak.modelstash.util.Haptics;
import com.sarthak.modelstash.util.InsetsHelper;
import com.sarthak.modelstash.util.ThemePrefs;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/**
 * Home screen: toolbar with logo, the current tab, and the bottom bar with the + button in
 * its middle. Four tabs: Home, Catalogue, Wishlist and Diary.
 *
 * Back on any tab but Home returns to Home; back on Home closes the app.
 * A new tab wipes in over the old one from the side it sits on in the bottom bar,
 * and tapping the tab you're already on scrolls it back to the top.
 */
public class MainActivity extends AppCompatActivity {

    /** Used by the "Search stash" launcher shortcut: open the Catalogue with the keyboard up. */
    public static final String ACTION_SEARCH = "com.sarthak.modelstash.action.SEARCH";

    private static final String STATE_TAB = "tab";

    /**
     * Multi-select on the Catalogue and Wishlist tabs: while kits are selected the
     * toolbar turns into a selection bar ("3 selected" with actions), the + button
     * is switched off, and back clears the selection. The tab supplies the actions.
     */
    public interface SelectionActions {
        void onCreateMenu(Menu menu);

        boolean onMenuItem(MenuItem item);

        /** The bar was closed (✕, back, or switching tab): clear the selection. */
        void onSelectionClosed();
    }

    private BottomNavigationView bottomNav;
    /** The whole bottom bar; messages appear just above it. */
    private View bottomBar;
    private View addButton;
    private AppBarLayout appBar;
    /** The tab on screen: R.id.nav_dashboard, nav_catalogue, nav_wishlist or nav_diary. */
    @IdRes
    private int currentTab = R.id.nav_dashboard;
    /** True while the Wishlist tab is showing: the + button then adds a wanted kit. */
    private boolean onWishlistTab;
    private MaterialToolbar toolbar;
    private MaterialToolbar selectionToolbar;
    @Nullable
    private SelectionActions selectionActions;
    private MainViewModel mainViewModel;
    private DataTaskViewModel dataTasks;
    @Nullable
    private AlertDialog progressDialog;
    @Nullable
    private TextView progressText;

    /** Opens the system file picker for a CSV to import. */
    private final ActivityResultLauncher<String[]> pickCsv =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    // Rows without a "list" column go to the Wishlist if you're on that tab.
                    dataTasks.importCsv(uri, onWishlistTab);
                }
            });

    // ---- Import & export: the system "save as" screen for the CSV ----

    private final ActivityResultLauncher<String> createCsv =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                if (uri != null) {
                    dataTasks.exportCsv(uri);
                }
            });

    /** While kits are selected, back clears the selection (before "back to Home"). */
    private final OnBackPressedCallback endSelectionOnBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            endSelection();
        }
    };

    /**
     * Back on any tab but Home goes to Home instead of closing the app. It's only
     * switched on while another tab is showing, so on Home, back behaves normally.
     */
    private final OnBackPressedCallback backToHome = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            bottomNav.setSelectedItemId(R.id.nav_dashboard);
        }
    };

    /**
     * Makes every tab wipe in as one solid sheet. Each tab's root gets the page
     * colour, so the old tab can't show through the new one while it slides, and
     * the cards' rise-in-one-by-one layout animation is switched off, so nothing
     * inside the tab moves on its own during the wipe.
     */
    private final FragmentManager.FragmentLifecycleCallbacks solidTabs =
            new FragmentManager.FragmentLifecycleCallbacks() {
                @Override
                public void onFragmentViewCreated(@NonNull FragmentManager fm, @NonNull Fragment f,
                                                  @NonNull View v, @Nullable Bundle savedInstanceState) {
                    if (v.getBackground() == null) {
                        v.setBackgroundColor(MaterialColors.getColor(v, android.R.attr.colorBackground));
                    }
                    clearLayoutAnimations(v);
                }
            };

    /** Removes android:layoutAnimation from a view tree; scheduleLayoutAnimation() then does nothing. */
    private static void clearLayoutAnimations(View view) {
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            group.setLayoutAnimation(null);
            for (int i = 0; i < group.getChildCount(); i++) {
                clearLayoutAnimations(group.getChildAt(i));
            }
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this); // must come before super.onCreate
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        InsetsHelper.applySystemBars(findViewById(R.id.main), true, false);

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayShowTitleEnabled(false); // our own logo + title are in the layout

        appBar = findViewById(R.id.app_bar);
        bottomBar = findViewById(R.id.bottom_bar);
        addButton = findViewById(R.id.button_add);
        addButton.setOnClickListener(v -> openAddScreen(onWishlistTab));

        getOnBackPressedDispatcher().addCallback(this, backToHome);
        getOnBackPressedDispatcher().addCallback(this, endSelectionOnBack); // added later = asked first

        selectionToolbar = findViewById(R.id.toolbar_selection);
        selectionToolbar.setNavigationOnClickListener(v -> endSelection());
        selectionToolbar.setOnMenuItemClickListener(item ->
                selectionActions != null && selectionActions.onMenuItem(item));

        mainViewModel = new ViewModelProvider(this).get(MainViewModel.class);
        dataTasks = new ViewModelProvider(this).get(DataTaskViewModel.class);
        dataTasks.progress().observe(this, this::showProgress);
        dataTasks.events().observe(this, this::onDataEvent);

        // "Deleted … UNDO" after deleting a kit (here, on its page, or several at once).
        UndoDeleteSnackbar.attach(this, findViewById(R.id.main), bottomBar);
        getSupportFragmentManager().registerFragmentLifecycleCallbacks(solidTabs, false);

        bottomNav = findViewById(R.id.bottom_nav);
        View emptySlot = bottomNav.findViewById(R.id.nav_add); // under the + button: nothing for TalkBack to read
        if (emptySlot != null) {
            emptySlot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        bottomNav.setOnItemSelectedListener(item -> {
            Haptics.tick(bottomNav);
            showTab(item.getItemId());
            return true;
        });
        // Already on this tab: glide back to the top instead of rebuilding it.
        bottomNav.setOnItemReselectedListener(item -> scrollCurrentTabToTop());

        if (savedInstanceState == null) {
            showTab(R.id.nav_dashboard);
        } else {
            // After rotation the FragmentManager restores the fragment itself;
            // only our own notes about which tab it is need restoring.
            applyTabState(savedInstanceState.getInt(STATE_TAB, R.id.nav_dashboard));
        }
        if (savedInstanceState == null) {
            handleShortcut(getIntent());
            offerWaitingRestore();
        }
    }

    /**
     * Signed in on this phone (for example, Android restored the app with its sign-in
     * on a new phone) but the restore offer was never answered: automatic backup is
     * waiting for that, so say so, with a shortcut to the Account screen.
     */
    private void offerWaitingRestore() {
        if (!AccountActivity.needsRestoreDecision(this)) {
            return;
        }
        Snackbar.make(findViewById(R.id.main), R.string.restore_waiting, Snackbar.LENGTH_INDEFINITE)
                .setAnchorView(bottomBar)
                .setAction(R.string.restore_open, v -> startActivity(AccountActivity.intent(this, true)))
                .show();
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleShortcut(intent);
    }

    /** The "Search stash" shortcut: Catalogue tab, search field focused, keyboard up. */
    private void handleShortcut(@Nullable Intent intent) {
        if (intent == null || !ACTION_SEARCH.equals(intent.getAction())) {
            return;
        }
        intent.setAction(Intent.ACTION_MAIN); // handled; don't repeat it
        mainViewModel.requestSearchFocus();
        bottomNav.setSelectedItemId(R.id.nav_catalogue);
    }

    @Override
    protected void onDestroy() {
        if (progressDialog != null) {
            progressDialog.dismiss(); // shown again by the new screen after a rotation
            progressDialog = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB, currentTab);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_appearance) {
            chooseAppearance();
            return true;
        }
        if (item.getItemId() == R.id.action_data) {
            showDataMenu();
            return true;
        }
        if (item.getItemId() == R.id.action_account) {
            startActivity(AccountActivity.intent(this, false));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---- Called by the fragments ----

    /** Lets the dashboard's "See all" button and stat cards switch to the Catalogue tab. */
    public void openCatalogue() {
        bottomNav.setSelectedItemId(R.id.nav_catalogue);
    }

    public void openAddScreen() {
        openAddScreen(onWishlistTab);
    }

    /**
     * wishlist = true adds to the Wishlist instead of the owned catalogue. The add
     * screen wipes in over this one, like every other screen (see the theme).
     */
    public void openAddScreen(boolean wishlist) {
        startActivity(new Intent(this, AddEditModelActivity.class)
                .putExtra(AddEditModelActivity.EXTRA_WISHLIST, wishlist));
    }

    // ---- Tabs ----

    private void showTab(@IdRes int itemId) {
        endSelection(); // a selection belongs to the tab it was made on
        Fragment fragment;
        if (itemId == R.id.nav_catalogue) {
            fragment = new CatalogueFragment();
        } else if (itemId == R.id.nav_wishlist) {
            fragment = new WishlistFragment();
        } else if (itemId == R.id.nav_diary) {
            fragment = new DiaryFragment();
        } else {
            fragment = new DashboardFragment();
        }

        // Wipe: the whole new tab slides in over the old one, which drifts a little the
        // other way. It comes from the right when the tab sits to the right of the
        // current one in the bottom bar, and from the left otherwise, so the motion
        // always matches where your finger went. (FragmentContainerView draws the
        // incoming tab on top.)
        FragmentTransaction transaction = getSupportFragmentManager()
                .beginTransaction()
                .setReorderingAllowed(true);
        boolean firstTab = getSupportFragmentManager().findFragmentById(R.id.fragment_container) == null;
        if (!firstTab) { // the app's very first screen just appears; the splash screen hands over to it
            boolean forward = tabIndex(itemId) >= tabIndex(currentTab);
            transaction.setCustomAnimations(
                    forward ? R.anim.tab_wipe_in_from_right : R.anim.tab_wipe_in_from_left,
                    forward ? R.anim.tab_wipe_out_to_left : R.anim.tab_wipe_out_to_right);
        }
        transaction.replace(R.id.fragment_container, fragment).commit();

        appBar.setExpanded(true, true);
        applyTabState(itemId);
    }

    /** Position in the bottom bar: Home 0, Catalogue 1, Wishlist 2, Diary 3. */
    private static int tabIndex(@IdRes int itemId) {
        if (itemId == R.id.nav_catalogue) {
            return 1;
        }
        if (itemId == R.id.nav_wishlist) {
            return 2;
        }
        if (itemId == R.id.nav_diary) {
            return 3;
        }
        return 0;
    }

    /** Back-button behaviour, what the + button adds, and the Wishlist flag for one tab. */
    private void applyTabState(@IdRes int itemId) {
        currentTab = itemId;
        onWishlistTab = itemId == R.id.nav_wishlist;
        backToHome.setEnabled(itemId != R.id.nav_dashboard);
        addButton.setContentDescription(getText(onWishlistTab ? R.string.add_to_wishlist : R.string.add_model));
    }

    /** Smoothly scrolls the visible tab back to its top, and brings the toolbar back. */
    private void scrollCurrentTabToTop() {
        Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        View root = fragment != null ? fragment.getView() : null;
        View scrollable = root != null ? findMainScroller(root) : null;
        if (scrollable instanceof RecyclerView) {
            ((RecyclerView) scrollable).smoothScrollToPosition(0);
        } else if (scrollable instanceof NestedScrollView) {
            ((NestedScrollView) scrollable).smoothScrollTo(0, 0);
        }
        appBar.setExpanded(true, true);
        Haptics.tick(bottomNav);
    }

    /**
     * The tab's main vertical scroller: the first NestedScrollView or vertical
     * RecyclerView, searching level by level, so the Home tab's sideways
     * carousels inside its scroll view are never picked by mistake.
     */
    @Nullable
    private static View findMainScroller(View root) {
        ArrayDeque<View> queue = new ArrayDeque<>();
        queue.add(root);
        while (!queue.isEmpty()) {
            View view = queue.poll();
            if (view instanceof NestedScrollView) {
                return view;
            }
            if (view instanceof RecyclerView) {
                RecyclerView.LayoutManager lm = ((RecyclerView) view).getLayoutManager();
                boolean horizontal = lm instanceof LinearLayoutManager
                        && ((LinearLayoutManager) lm).getOrientation() == RecyclerView.HORIZONTAL;
                if (!horizontal) {
                    return view;
                }
            }
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) {
                    queue.add(group.getChildAt(i));
                }
            }
        }
        return null;
    }

    // ---- Multi-select (called by the Catalogue and Wishlist tabs) ----

    /** Shows the selection bar with the tab's actions in place of the toolbar. */
    public void startSelection(SelectionActions actions) {
        if (selectionActions == actions) {
            return;
        }
        if (selectionActions != null) {
            endSelection();
        }
        selectionActions = actions;
        Menu menu = selectionToolbar.getMenu();
        menu.clear();
        actions.onCreateMenu(menu);
        toolbar.setVisibility(View.GONE);
        selectionToolbar.setVisibility(View.VISIBLE);
        appBar.setExpanded(true, true);
        setAddEnabled(false);
        endSelectionOnBack.setEnabled(true);
        Haptics.tick(selectionToolbar);
    }

    public void setSelectionTitle(CharSequence title) {
        selectionToolbar.setTitle(title);
    }

    /** Puts the normal toolbar back and tells the tab to clear its selection. */
    public void endSelection() {
        SelectionActions actions = selectionActions;
        if (actions == null) {
            return;
        }
        selectionActions = null;
        selectionToolbar.setVisibility(View.GONE);
        toolbar.setVisibility(View.VISIBLE);
        setAddEnabled(true);
        endSelectionOnBack.setEnabled(false);
        actions.onSelectionClosed();
    }

    /** The + button is dimmed and does nothing while kits are selected. */
    private void setAddEnabled(boolean enabled) {
        addButton.setEnabled(enabled);
        addButton.animate().alpha(enabled ? 1f : 0.35f).setDuration(120).start();
    }

    public boolean isSelecting() {
        return selectionActions != null;
    }

    // ---- Import & export ----

    /**
     * Export / import the whole list as a CSV (your backup of the list; photos aren't
     * in it). The export line says when you last exported.
     */
    private void showDataMenu() {
        if (dataTasks.isBusy()) {
            return;
        }
        long last = dataTasks.lastExportAt();
        String export = last == 0
                ? getString(R.string.data_export_never)
                : getString(R.string.data_export_last, DateUtils.getRelativeTimeSpanString(
                last, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS));
        CharSequence[] items = {
                export,
                getString(R.string.data_import_csv)};
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.data_title)
                .setItems(items, (dialog, which) -> {
                    try {
                        if (which == 0) {
                            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
                            createCsv.launch("model-stash-" + today + ".csv");
                        } else {
                            // Some file managers label CSVs as plain text, so accept both.
                            pickCsv.launch(new String[]{"text/csv", "text/comma-separated-values",
                                    "text/plain", "*/*"});
                        }
                    } catch (ActivityNotFoundException e) {
                        showMessage(getString(R.string.error_no_files_app));
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** "Exporting…" / "Importing…" while a job runs; can't be dismissed, so a job can't start twice. */
    private void showProgress(@Nullable DataTaskViewModel.Progress progress) {
        if (progress == null) {
            if (progressDialog != null) {
                progressDialog.dismiss();
                progressDialog = null;
            }
            return;
        }
        if (progressDialog == null) {
            View view = getLayoutInflater().inflate(R.layout.dialog_progress, null);
            progressText = view.findViewById(R.id.text_progress);
            progressDialog = new MaterialAlertDialogBuilder(this)
                    .setTitle(progress.title)
                    .setView(view)
                    .setCancelable(false)
                    .show();
        }
        progressDialog.setTitle(progress.title);
        if (progressText != null) {
            progressText.setText(progress.total > 0
                    ? getString(R.string.task_progress, progress.done, progress.total)
                    : "");
        }
    }

    private void onDataEvent(@Nullable DataTaskViewModel.Event event) {
        if (event != null && event.take()) {
            showMessage(event.message);
        }
    }

    /** A short message at the bottom of the home screen (above the bottom bar). */
    public void showMessage(String message) {
        Snackbar.make(findViewById(R.id.main), message, Snackbar.LENGTH_LONG)
                .setAnchorView(bottomBar)
                .show();
    }

    // ---- Appearance ----

    private void chooseAppearance() {
        String[] options = {
                getString(R.string.appearance_dark),
                getString(R.string.appearance_light),
                getString(R.string.appearance_system)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.appearance)
                .setSingleChoiceItems(options, ThemePrefs.get(this), (dialog, which) -> {
                    dialog.dismiss();
                    ThemePrefs.set(this, which); // the ids match the array order: DARK, LIGHT, SYSTEM
                })
                .show();
    }
}
