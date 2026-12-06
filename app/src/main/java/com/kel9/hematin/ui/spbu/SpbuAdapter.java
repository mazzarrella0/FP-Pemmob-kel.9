package com.kel9.hematin.ui.spbu;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kel9.hematin.R;
import com.kel9.hematin.domain.FormatUtils;
import com.kel9.hematin.service.SpbuStation;

import java.util.ArrayList;
import java.util.List;

public class SpbuAdapter extends RecyclerView.Adapter<SpbuAdapter.SpbuViewHolder> {

    public interface SpbuActionListener {
        void onFocusMap(SpbuStation station);

        void onNavigate(SpbuStation station);
    }

    private final List<SpbuStation> items = new ArrayList<>();
    private final SpbuActionListener listener;

    public SpbuAdapter(SpbuActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<SpbuStation> stations) {
        items.clear();
        if (stations != null) {
            items.addAll(stations);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SpbuViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_spbu_station, parent, false);
        return new SpbuViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull SpbuViewHolder holder, int position) {
        SpbuStation item = items.get(position);
        holder.tvName.setText(item.name);
        holder.tvDist.setText(FormatUtils.formatDistanceKm(item.distanceKm));
        holder.tvDetails.setText(item.brand + " • " + item.details);
        holder.btnFocus.setOnClickListener(v -> listener.onFocusMap(item));
        holder.btnNav.setOnClickListener(v -> listener.onNavigate(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class SpbuViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvDist;
        final TextView tvDetails;
        final View btnFocus;
        final View btnNav;

        SpbuViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_spbu_name);
            tvDist = itemView.findViewById(R.id.tv_spbu_distance);
            tvDetails = itemView.findViewById(R.id.tv_spbu_details);
            btnFocus = itemView.findViewById(R.id.btn_spbu_focus_map);
            btnNav = itemView.findViewById(R.id.btn_spbu_navigate);
        }
    }
}
