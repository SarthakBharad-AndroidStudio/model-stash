package com.sarthak.modelstash.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.sarthak.modelstash.R;
import com.sarthak.modelstash.data.ModelRepository;

import java.time.LocalDate;

/**
 * Tab 4, the build diary: this year's builds at the top, then every kit you
 * started or finished, month by month, newest first. Tap a line to open the kit.
 *
 * It fills itself: the dates come from changing a kit's stage (the Status row on
 * a kit's page, the edit screen, multi-select), so there's nothing to type here.
 */
public class DiaryFragment extends Fragment {

    public DiaryFragment() {
        super(R.layout.fragment_diary);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        RecyclerView list = view.findViewById(R.id.list_diary);
        DiaryAdapter adapter = new DiaryAdapter(
                (kit, photo) -> ModelDetailActivity.start(requireActivity(), kit.id, photo));
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        // Observing, so a kit you finish or edit from here shows up as soon as you're back.
        ModelRepository.get(requireContext()).getAll().observe(getViewLifecycleOwner(), kits ->
                adapter.submitList(DiaryAdapter.rows(kits, LocalDate.now())));
    }
}
