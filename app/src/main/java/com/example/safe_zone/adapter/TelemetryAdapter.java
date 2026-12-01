package com.example.safe_zone.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.safe_zone.R;
import com.example.safe_zone.model.LocationFix;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TelemetryAdapter extends RecyclerView.Adapter<TelemetryAdapter.ViewHolder> {

    private List<LocationFix> list = new ArrayList<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    public void setItems(List<LocationFix> newItems) {
        this.list = newItems != null ? newItems : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_telemetry, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LocationFix item = list.get(position);
        holder.tvTime.setText(timeFormat.format(new Date(item.getTimestampMs())));
        int speedKmh = (int) (item.getSpeed() * 3.6);
        holder.tvSpeed.setText(speedKmh + " km/h");
        holder.tvCoords.setText(String.format(Locale.getDefault(), "%.5f, %.5f", item.getLat(), item.getLng()));
        holder.tvBattery.setText(item.getBatteryPercent() >= 0 ? item.getBatteryPercent() + "%" : "--");
        holder.tvNetwork.setText(item.getNetwork());
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime, tvSpeed, tvCoords, tvBattery, tvNetwork;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvSpeed = itemView.findViewById(R.id.tv_speed);
            tvCoords = itemView.findViewById(R.id.tv_coords);
            tvBattery = itemView.findViewById(R.id.tv_battery);
            tvNetwork = itemView.findViewById(R.id.tv_network);
        }
    }
}
