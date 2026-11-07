package com.example.myapplication.ui.inventory;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.data.ItemDB;

import java.util.Objects;

public class PartListAdapter extends ListAdapter<ItemDB, PartListAdapter.ViewHolder> {

    private final OnPartClick listener;
    public interface OnPartClick{
        void onOpen(ItemDB part);
    }

    public PartListAdapter(OnPartClick listener){
        super(DIFF);
        this.listener = listener;
    }

    //Tells the list which rows changed, so only those are redrawn
    private static final DiffUtil.ItemCallback<ItemDB> DIFF = new DiffUtil.ItemCallback<ItemDB> (){
        @Override
        public boolean areItemsTheSame(@NonNull ItemDB a, @NonNull ItemDB b) {
            return a.id == b.id;
        }
        @Override
        public boolean areContentsTheSame(@NonNull ItemDB a, @NonNull ItemDB b) {
            return a.itemQuant == b.itemQuant && a.partNumber.equals(b.partNumber) && Objects.equals(a.itemName, b.itemName) && Objects.equals(a.itemLoc, b.itemLoc);
        }
    };

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name;
        TextView quantity;
        TextView location;

        public ViewHolder(View row){
            super(row);
            name = row.findViewById(R.id.Item);
            quantity = row.findViewById(R.id.ItemQuant);
            location = row.findViewById(R.id.ItemLoc);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View row = LayoutInflater.from(parent.getContext()).inflate(R.layout.cell_layout, parent, false);
        return new ViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        ItemDB part = getItem(position);
        holder.name.setText(part.itemName);
        holder.quantity.setText(String.valueOf(part.itemQuant));
        holder.location.setText(part.itemLoc);
        holder.itemView.setOnClickListener(v -> listener.onOpen(part));

    }
}
