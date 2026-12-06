package com.kel9.hematin.ui.profile;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.kel9.hematin.R;
import com.kel9.hematin.data.VehicleProfileEntity;
import com.kel9.hematin.domain.FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class VehicleProfileAdapter extends RecyclerView.Adapter<VehicleProfileAdapter.VehicleViewHolder> {

    public interface ActionListener {
        void onActivate(VehicleProfileEntity entity);

        void onEdit(VehicleProfileEntity entity);

        void onDelete(VehicleProfileEntity entity);
    }

    private final List<VehicleProfileEntity> items = new ArrayList<>();
    private final ActionListener listener;

    public VehicleProfileAdapter(ActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<VehicleProfileEntity> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VehicleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_vehicle_profile, parent, false);
        return new VehicleViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VehicleViewHolder holder, int position) {
        VehicleProfileEntity item = items.get(position);
        holder.tvName.setText(item.name);
        holder.tvBadge.setVisibility(item.isActive ? View.VISIBLE : View.GONE);
        holder.btnActivate.setVisibility(item.isActive ? View.GONE : View.VISIBLE);

        String details = item.vehicleType + " • " + item.fuelType
                + " • " + FormatUtils.formatEfficiency(item.efficiencyKmPerLiter)
                + " • " + FormatUtils.formatRupiah(item.fuelPricePerLiter) + "/liter";
        holder.tvDetails.setText(details);

        holder.card.setStrokeWidth(item.isActive ? 4 : 2);
        holder.card.setStrokeColor(item.isActive ? Color.parseColor("#0F766E") : Color.parseColor("#CBD5E1"));

        holder.btnActivate.setOnClickListener(v -> listener.onActivate(item));
        holder.btnEdit.setOnClickListener(v -> listener.onEdit(item));
        holder.btnDelete.setOnClickListener(v -> listener.onDelete(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VehicleViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final TextView tvName;
        final TextView tvBadge;
        final TextView tvDetails;
        final View btnActivate;
        final View btnEdit;
        final View btnDelete;

        VehicleViewHolder(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.card_vehicle_item);
            tvName = itemView.findViewById(R.id.tv_item_vehicle_name);
            tvBadge = itemView.findViewById(R.id.tv_item_vehicle_active_badge);
            tvDetails = itemView.findViewById(R.id.tv_item_vehicle_details);
            btnActivate = itemView.findViewById(R.id.btn_item_activate);
            btnEdit = itemView.findViewById(R.id.btn_item_edit);
            btnDelete = itemView.findViewById(R.id.btn_item_delete);
        }
    }
}
