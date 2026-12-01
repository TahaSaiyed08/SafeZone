package com.example.safe_zone.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.safe_zone.R;
import com.example.safe_zone.model.Geofence;
import com.example.safe_zone.model.GeofenceType;

import java.util.ArrayList;
import java.util.List;

public class GeofenceAdapter extends RecyclerView.Adapter<GeofenceAdapter.ViewHolder> {

    public interface OnGeofenceDeleteListener {
        void onDelete(Geofence geofence, int position);
    }

    private List<Geofence> list = new ArrayList<>();
    private final OnGeofenceDeleteListener deleteListener;
    private boolean isReadOnly = false;

    public GeofenceAdapter(OnGeofenceDeleteListener deleteListener) {
        this.deleteListener = deleteListener;
    }

    public void setReadOnly(boolean readOnly) {
        this.isReadOnly = readOnly;
        notifyDataSetChanged();
    }

    public void setItems(List<Geofence> newItems) {
        this.list = newItems != null ? newItems : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_geofence, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Geofence item = list.get(position);
        holder.tvName.setText(item.getName());
        boolean isWalking = item.getType() == GeofenceType.WALKING_ONLY;
        holder.tvTypeChip.setText(isWalking ? "Walking-only" : "General");
        holder.tvPointCount.setText(item.getVertices().size() + " boundary points");

        if (isReadOnly) {
            holder.btnDelete.setVisibility(View.GONE);
        } else {
            holder.btnDelete.setVisibility(View.VISIBLE);
            holder.btnDelete.setOnClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onDelete(item, holder.getAdapterPosition());
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvTypeChip, tvPointCount;
        ImageButton btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_zone_name);
            tvTypeChip = itemView.findViewById(R.id.tv_zone_type_chip);
            tvPointCount = itemView.findViewById(R.id.tv_point_count);
            btnDelete = itemView.findViewById(R.id.btn_delete_zone);
        }
    }
}
