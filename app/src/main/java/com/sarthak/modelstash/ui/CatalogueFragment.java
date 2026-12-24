package com.sarthak.modelstash.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.sarthak.modelstash.R;
import com.sarthak.modelstash.data.ModelKit;
import com.sarthak.modelstash.util.BuildStatus;
import com.sarthak.modelstash.util.Haptics;
import com.sarthak.modelstash.util.KitSearch;
import com.sarthak.modelstash.util.ModelSort;

import java.util.List;

/**
 * Tab 2: every model as a grid of covers, with search, stage tabs, sorting and a clear "do I own it?" answer.
 * Hold a cover to select several (set status, delete). The "Search stash" shortcut
 * lands here with the keyboard up.
 */
public class CatalogueFragment extends Fragment {

    private MainViewModel viewModel;
    private TextView totalText;
    private MaterialCardView statusCard;
    private ImageView statusIcon;
    private TextView statusText;
    private MaterialButton addButton;
    private boolean listAnimated;
    /** Everything you own, so a filtered count can say "showing 4 of 46". */
    private int totalOwned;
    @Nullable
    private KitSelection selection;

    public CatalogueFragment() {
        super(R.layout.fragment_catalogue);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        TextInputEditText searchInput = view.findViewById(R.id.input_search);
        MaterialButton sortButton = view.findViewById(R.id.button_sort);
        TabLayout stageTabs = view.findViewById(R.id.tabs_stage);
        totalText = view.findViewById(R.id.text_total);
        statusCard = view.findViewById(R.id.card_status);
        statusIcon = view.findViewById(R.id.icon_status);
        statusText = view.findViewById(R.id.text_status);
        addButton = view.findViewById(R.id.button_add_searched);
        RecyclerView grid = view.findViewById(R.id.list_models);

        ModelAdapter adapter = new ModelAdapter(R.layout.item_model_grid,
                (model, photo) -> ModelDetailActivity.start(requireActivity(), model.id, photo));
        grid.setLayoutManager(new GridLayoutManager(
                requireContext(), getResources().getInteger(R.integer.grid_columns)));
        grid.setAdapter(adapter);
        selection = new KitSelection(this, adapter, false, savedInstanceState);

        // Search
        if (savedInstanceState == null) {
            searchInput.setText(viewModel.getQuery()); // keep the search when coming back to this tab
        }
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                viewModel.setQuery(s.toString());
            }
        });

        // Sort order: a button that says the current one and opens the four choices
        showSortMode(sortButton);
        sortButton.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(requireContext(), sortButton);
            menu.inflate(R.menu.menu_sort);
            MenuItem current = menu.getMenu().findItem(menuItemFor(viewModel.getSortMode()));
            current.setChecked(true);
            menu.setOnMenuItemClickListener(item -> {
                Haptics.tick(sortButton);
                viewModel.setSortMode(modeFor(item.getItemId()));
                showSortMode(sortButton);
                grid.scrollToPosition(0);
                return true;
            });
            menu.show();
        });

        // Build-stage tabs. Home can set the stage before switching tabs, so the
        // selected one follows the view model rather than the other way round.
        TabLayout.Tab initial = stageTabs.getTabAt(tabFor(viewModel.getStatusFilter()));
        if (initial != null) {
            initial.select();
        }
        stageTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                Haptics.tick(stageTabs);
                viewModel.setStatusFilter(statusFor(tab.getPosition()));
                grid.scrollToPosition(0);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                grid.smoothScrollToPosition(0);
            }
        });

        viewModel.stats.observe(getViewLifecycleOwner(), stats -> totalOwned = stats.total);

        addButton.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AddEditModelActivity.class);
            intent.putExtra(AddEditModelActivity.EXTRA_PREFILL_NAME, viewModel.getQuery().trim());
            startActivity(intent);
        });

        // The "Search stash" shortcut: focus the field and bring the keyboard up.
        viewModel.focusSearchRequests().observe(getViewLifecycleOwner(), focus -> {
            if (!Boolean.TRUE.equals(focus)) {
                return;
            }
            viewModel.searchFocused();
            searchInput.postDelayed(() -> { // after the tab has wiped in
                if (getView() == null) {
                    return;
                }
                searchInput.requestFocus();
                WindowCompat.getInsetsController(requireActivity().getWindow(), searchInput)
                        .show(WindowInsetsCompat.Type.ime());
            }, 350);
        });

        KitSelection kitSelection = selection;
        viewModel.visibleModels.observe(getViewLifecycleOwner(), models -> {
            adapter.submitList(models, kitSelection::onListShown);
            showOwnership(models);
            if (!listAnimated && !models.isEmpty()) {
                listAnimated = true;
                grid.scheduleLayoutAnimation(); // cards rise in one after another, once
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selection != null) {
            selection.save(outState);
        }
    }

    @Override
    public void onDestroyView() {
        if (selection != null) {
            selection.end();
            selection = null;
        }
        super.onDestroyView();
    }

    /** "Sort: A–Z" on the button. */
    private void showSortMode(MaterialButton button) {
        button.setText(getString(R.string.sort_button, getString(labelFor(viewModel.getSortMode()))));
    }

    @StringRes
    private static int labelFor(ModelSort.Mode mode) {
        switch (mode) {
            case NEWEST:
                return R.string.sort_newest;
            case SCALE:
                return R.string.sort_scale;
            case PRICE:
                return R.string.sort_price;
            case NAME:
            default:
                return R.string.sort_name;
        }
    }

    @IdRes
    private static int menuItemFor(ModelSort.Mode mode) {
        switch (mode) {
            case NEWEST:
                return R.id.sort_newest;
            case SCALE:
                return R.id.sort_scale;
            case PRICE:
                return R.id.sort_price;
            case NAME:
            default:
                return R.id.sort_name;
        }
    }

    private static ModelSort.Mode modeFor(@IdRes int menuItem) {
        if (menuItem == R.id.sort_newest) {
            return ModelSort.Mode.NEWEST;
        }
        if (menuItem == R.id.sort_scale) {
            return ModelSort.Mode.SCALE;
        }
        if (menuItem == R.id.sort_price) {
            return ModelSort.Mode.PRICE;
        }
        return ModelSort.Mode.NAME;
    }

    /** Tab 0 is All; after it, one tab per stage in BuildStatus order (0, 1, 2). */
    private static int tabFor(int status) {
        return status == MainViewModel.STATUS_ANY ? 0 : BuildStatus.clamp(status) + 1;
    }

    private static int statusFor(int tab) {
        return tab <= 0 ? MainViewModel.STATUS_ANY : BuildStatus.clamp(tab - 1);
    }

    /**
     * The line above the grid ("You own 8 models", "Showing 3 of 8") and, while you
     * search, the status card: green "you own it" or red "you don't".
     */
    private void showOwnership(List<ModelKit> results) {
        String query = viewModel.getQuery().trim();

        boolean narrowed = !query.isEmpty() || viewModel.getStatusFilter() != MainViewModel.STATUS_ANY;
        totalText.setText(narrowed
                ? getString(R.string.catalogue_filtered, results.size(), Math.max(totalOwned, results.size()))
                : getResources().getQuantityString(R.plurals.catalogue_total, results.size(), results.size()));

        statusCard.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
        if (query.isEmpty()) {
            return;
        }

        // "f14d tomcat" is an exact match for "F-14D Tomcat": case, accents and punctuation don't count.
        boolean exactMatch = false;
        for (ModelKit m : results) {
            if (KitSearch.sameName(m.name, query)) {
                exactMatch = true;
                break;
            }
        }

        if (!results.isEmpty() && viewModel.showingCloseMatches()) {
            // Only found by forgiving a typo ("hasegwa"): probably yours, but check.
            statusText.setText(getResources().getQuantityString(
                    R.plurals.status_close_matches, results.size(), results.size(), query));
            statusIcon.setImageResource(R.drawable.ic_search);
            paintStatus(MaterialColors.getColor(statusCard,
                            com.google.android.material.R.attr.colorSecondaryContainer),
                    MaterialColors.getColor(statusCard,
                            com.google.android.material.R.attr.colorOnSecondaryContainer));
            statusIcon.setVisibility(View.VISIBLE);
            addButton.setVisibility(View.VISIBLE);
            return;
        }

        if (results.isEmpty()) {
            statusText.setText(getString(R.string.status_not_owned, query));
            statusIcon.setImageResource(R.drawable.ic_close);
            paintStatus(MaterialColors.getColor(statusCard,
                            com.google.android.material.R.attr.colorErrorContainer),
                    MaterialColors.getColor(statusCard,
                            com.google.android.material.R.attr.colorOnErrorContainer));
        } else {
            statusText.setText(exactMatch
                    ? getString(R.string.status_owned, query)
                    : getResources().getQuantityString(
                    R.plurals.status_partial_matches, results.size(), results.size(), query));
            statusIcon.setImageResource(R.drawable.ic_check);
            paintStatus(ContextCompat.getColor(requireContext(), R.color.c_owned_container),
                    ContextCompat.getColor(requireContext(), R.color.c_owned));
        }
        statusIcon.setVisibility(View.VISIBLE);

        // Offer to add it unless you already own something with exactly this name.
        addButton.setVisibility(exactMatch ? View.GONE : View.VISIBLE);
    }

    private void paintStatus(int background, int foreground) {
        statusCard.setCardBackgroundColor(background);
        statusText.setTextColor(foreground);
        statusIcon.setImageTintList(ColorStateList.valueOf(foreground));
        addButton.setTextColor(foreground);
        addButton.setIconTint(ColorStateList.valueOf(foreground));
    }
}
