package com.kel9.hematin.ui.history;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kel9.hematin.R;
import com.kel9.hematin.data.TripRecordEntity;
import com.kel9.hematin.domain.FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class TripHistoryAdapter extends RecyclerView.Adapter<TripHistoryAdapter.HistoryViewHolder> {

    public interface DeleteListener {
        void onDeleteTrip(TripRecordEntity trip);
    }

    private final List<TripRecordEntity> items = new ArrayList<>();
    private final DeleteListener deleteListener;

    public TripHistoryAdapter(DeleteListener deleteListener) {
        this.deleteListener = deleteListener;
    }

    public void setItems(List<TripRecordEntity> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_trip_history, parent, false);
        return new HistoryViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        TripRecordEntity t = items.get(position);
        holder.tvDate.setText(FormatUtils.formatDateTime(t.timestamp));
        holder.tvCost.setText(FormatUtils.formatRupiah(t.estimatedCostRp));
        holder.tvRoute.setText(t.originName + " → " + t.destinationName);
        holder.tvMetrics.setText(FormatUtils.formatDistanceKm(t.distanceKm)
                + " • " + FormatUtils.formatLiters(t.estimatedLiters)
                + " • " + t.vehicleName + " (" + t.fuelType + ")");
        holder.tvDriving.setText("Indikator: " + t.drivingSummary + " (Skor " + t.drivingScore + "/100)");
        holder.btnDelete.setOnClickListener(v -> deleteListener.onDeleteTrip(t));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDate;
        final TextView tvCost;
        final TextView tvRoute;
        final TextView tvMetrics;
        final TextView tvDriving;
        final View btnDelete;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tv_hist_date);
            tvCost = itemView.findViewById(R.id.tv_hist_cost);
            tvRoute = itemView.findViewById(R.id.tv_hist_route);
            tvMetrics = itemView.findViewById(R.id.tv_hist_metrics);
            tvDriving = itemView.findViewById(R.id.tv_hist_driving_summary);
            btnDelete = itemView.findViewById(R.id.btn_hist_delete);
        }
    }
}
