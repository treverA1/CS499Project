package com.example.myapplication.ui.manage;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.SMSAct;
import com.example.myapplication.data.ItemDB;
import com.example.myapplication.ui.RequireLoginActivity;
import com.example.myapplication.ui.inventory.PartListAdapter;

/** Management screen: forwards input to ManagePartViewModel and draws the selected part. */
public class ManagePartActivity extends RequireLoginActivity {

    public static final String EXTRA_PART_ID = "partId";

    private ManagePartViewModel viewModel;
    private EditText searchText;
    private TextView partDetails;
    private Button decBtn;
    private Button incBtn;
    private Button removeBtn;
    private EditText newNameText;
    private EditText newPartNumberText;
    private EditText newQuantityText;
    private EditText newLocationText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;

        // Technicians can look up and adjust parts but can't add or remove them
        if (!viewModel.isSupervisor()) {
            findViewById(R.id.addSection).setVisibility(View.GONE);
            removeBtn.setVisibility(View.GONE);
        }

        setContentView(R.layout.activity_manage_part);

        searchText = findViewById(R.id.searchText);
        partDetails = findViewById(R.id.partDetails);
        decBtn = findViewById(R.id.decBtn);
        incBtn = findViewById(R.id.incBtn);
        removeBtn = findViewById(R.id.removeBtn);
        newNameText = findViewById(R.id.newNameText);
        newPartNumberText = findViewById(R.id.newPartNumberText);
        newQuantityText = findViewById(R.id.newQuantityText);
        newLocationText = findViewById(R.id.newLocationText);
        Button addBtn = findViewById(R.id.addBtn);
        Button smsBtn = findViewById(R.id.smsBtn);
        Button backBtn = findViewById(R.id.backBtn);
        TextView noResultsText = findViewById(R.id.noResultsText);
        RecyclerView resultsList = findViewById(R.id.searchResults);
        resultsList.setLayoutManager(new LinearLayoutManager(this));
        PartListAdapter resultsAdapter = new PartListAdapter(part -> viewModel.selectPart(part.id));
        resultsList.setAdapter(resultsAdapter);

        viewModel = new ViewModelProvider(this, ManagePartViewModel.FACTORY).get(ManagePartViewModel.class);

        viewModel.getSearchResults().observe(this, results -> {
            resultsAdapter.submitList(results);
            noResultsText.setVisibility(
                    results.isEmpty() && searchText.length() > 0 ? View.VISIBLE : View.GONE);
        });

        // Opened from a row in the inventory list: select that part (only on first creation)
        int partId = getIntent().getIntExtra(EXTRA_PART_ID, -1);
        if (partId != -1 && savedInstanceState == null) {
            viewModel.selectPart(partId);
        }

        searchText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                viewModel.search(s.toString());
            }
        });

        //buttons
        decBtn.setOnClickListener(v -> viewModel.decrease());
        incBtn.setOnClickListener(v -> viewModel.increase());
        removeBtn.setOnClickListener(v -> confirmRemove());

        addBtn.setOnClickListener(v -> viewModel.add(
                newNameText.getText().toString(),
                newPartNumberText.getText().toString(),
                newQuantityText.getText().toString(),
                newLocationText.getText().toString()));
        smsBtn.setOnClickListener(v -> startActivity(new Intent(this, SMSAct.class)));
        backBtn.setOnClickListener(v -> finish());

        viewModel.getSelectedPart().observe(this, this::showPart);
        viewModel.getMessage().observe(this, text -> {
            if (text != null) {
                Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
                viewModel.messageShown();
            }
        });
    }

    private void showPart(ItemDB part) {
        boolean hasPart = part != null && part.active;
        decBtn.setEnabled(hasPart);
        incBtn.setEnabled(hasPart);
        removeBtn.setEnabled(hasPart);

        if (hasPart) {
            partDetails.setText(getString(R.string.part_details,
                    part.partNumber, part.itemName, part.itemQuant, part.itemLoc));
        } else {
            partDetails.setText(R.string.no_part_selected);
        }
    }

    private void confirmRemove() {
        ItemDB part = viewModel.getSelectedPart().getValue();
        if (part == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Remove part?")
                .setMessage("Remove " + part.itemName + " (" + part.partNumber + ") from inventory?")
                .setPositiveButton("Remove", (dialog, which) -> viewModel.remove())
                .setNegativeButton("Cancel", null)
                .show();
    }
}