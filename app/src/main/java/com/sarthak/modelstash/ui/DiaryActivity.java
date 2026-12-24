package com.sarthak.modelstash.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.sarthak.modelstash.R;
import com.sarthak.modelstash.data.ModelRepository;
import com.sarthak.modelstash.util.InsetsHelper;

import java.time.LocalDate;

/**
 * The build diary, opened from the toolbar on the home screen: this year's builds
 * at the top, then every kit you started or finished, month by month, newest
 * first. Tap a line to open the kit.
 *
 * It fills itself: the dates come from changing a kit's stage (the status chip on
 * a kit's page, the edit screen, multi-select), so there's nothing to type here.
 */
public class DiaryActivity extends AppCompatActivity {

    public static void start(Context context) {
        context.startActivity(new Intent(context, DiaryActivity.class));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_diary);
        InsetsHelper.applySystemBars(findViewById(R.id.root), true, true);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.diary_title);
        }

        RecyclerView list = findViewById(R.id.list_diary);
        DiaryAdapter adapter = new DiaryAdapter(
                (kit, photo) -> ModelDetailActivity.start(this, kit.id, photo));
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        // "Deleted … UNDO" when you come back here from deleting a kit.
        UndoDeleteSnackbar.attach(this, findViewById(R.id.root), null);

        // Observing, so a kit you finish or edit from here shows up as soon as you're back.
        ModelRepository.get(this).getAll().observe(this, kits ->
                adapter.submitList(DiaryAdapter.rows(kits, LocalDate.now())));
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
