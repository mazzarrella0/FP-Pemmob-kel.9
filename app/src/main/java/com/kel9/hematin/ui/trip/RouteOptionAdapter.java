package com.kel9.hematin.ui.trip;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.kel9.hematin.R;
import com.kel9.hematin.domain.FormatUtils;
import com.kel9.hematin.service.RouteOption;

import java.util.ArrayList;
import java.util.List;

public class RouteOptionAdapter extends RecyclerView.Adapter<RouteOptionAdapter.RouteViewHolder> {

    public interface OnRouteSelectedListener {
        void onRouteSelected(int index, RouteOption option);
    }

    private final List<RouteOption> items = new ArrayList<>();
    private int selectedIndex = 0;
    private final OnRouteSelectedListener listener;

    public RouteOptionAdapter(OnRouteSelectedListener listener) {
        this.listener = listener;
    }

    public void setRoutes(List<RouteOption> routes) {
        items.clear();
        if (routes != null) {
            items.addAll(routes);
        }
        selectedIndex = 0;
        notifyDataSetChanged();
    }

    public RouteOption getSelectedRoute() {
        if (selectedIndex >= 0 && selectedIndex < items.size()) {
            return items.get(selectedIndex);
        }
        return null;
    }

    @NonNull
    @Override
    public RouteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_route_option, parent, false);
        return new RouteViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull RouteViewHolder holder, int position) {
        RouteOption item = items.get(position);
        boolean selected = position == selectedIndex;

        holder.tvTitle.setText(item.routeTitle);
        holder.tvCost.setText(FormatUtils.formatRupiah(item.estimatedCostRp));
        String metrics = FormatUtils.formatDistanceKm(item.distanceKm)
                + " • " + FormatUtils.formatDurationMinutes(item.durationMinutes)
                + " • " + FormatUtils.formatLiters(item.estimatedLiters)
                + " • PP: " + FormatUtils.formatRupiah(item.roundTripCostRp);
        holder.tvMetrics.setText(metrics);
        holder.tvSource.setText("Sumber rute: " + item.sourceLabel);

        holder.card.setStrokeWidth(selected ? 4 : 2);
        holder.card.setStrokeColor(selected ? Color.parseColor("#0F766E") : Color.parseColor("#CBD5E1"));

        holder.itemView.setOnClickListener(v -> {
            int old = selectedIndex;
            selectedIndex = holder.getBindingAdapterPosition();
            notifyItemChanged(old);
            notifyItemChanged(selectedIndex);
            if (listener != null && selectedIndex != RecyclerView.NO_POSITION) {
                listener.onRouteSelected(selectedIndex, items.get(selectedIndex));
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class RouteViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final TextView tvTitle;
        final TextView tvCost;
        final TextView tvMetrics;
        final TextView tvSource;

        RouteViewHolder(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.card_route_option);
            tvTitle = itemView.findViewById(R.id.tv_route_title);
            tvCost = itemView.findViewById(R.id.tv_route_cost);
            tvMetrics = itemView.findViewById(R.id.tv_route_metrics);
            tvSource = itemView.findViewById(R.id.tv_route_source);
        }
    }
}
