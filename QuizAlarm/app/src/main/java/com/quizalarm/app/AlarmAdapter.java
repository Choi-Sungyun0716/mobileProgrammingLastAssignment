package com.quizalarm.app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class AlarmAdapter extends RecyclerView.Adapter<AlarmAdapter.Holder> {
    public interface Listener {
        void onClick(Alarm alarm);

        void onToggle(Alarm alarm, boolean enabled);

        void onLongClick(Alarm alarm);
    }

    private final List<Alarm> alarms = new ArrayList<>();
    private final Listener listener;

    public AlarmAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Alarm> next) {
        alarms.clear();
        alarms.addAll(next);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_alarm, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Alarm alarm = alarms.get(position);
        Context context = holder.itemView.getContext();
        holder.timeText.setText(alarm.timeText());
        holder.metaText.setText(Domain.label(context, alarm.domain)
                + " · " + alarm.questionCount + "문제 · 목표 " + alarm.targetAccuracy + "%");
        holder.repeatText.setText(alarm.repeatLabel(context));
        int timeColor = ContextCompat.getColor(context, alarm.enabled ? R.color.ink : R.color.muted);
        int repeatColor = ContextCompat.getColor(context, alarm.enabled ? R.color.blue : R.color.muted);
        holder.timeText.setTextColor(timeColor);
        holder.repeatText.setTextColor(repeatColor);
        holder.enabledSwitch.setOnCheckedChangeListener(null);
        holder.enabledSwitch.setChecked(alarm.enabled);
        holder.enabledSwitch.setOnCheckedChangeListener((button, checked) -> listener.onToggle(alarm, checked));
        holder.itemView.setOnClickListener(v -> listener.onClick(alarm));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onLongClick(alarm);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return alarms.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView timeText;
        final TextView metaText;
        final TextView repeatText;
        final SwitchCompat enabledSwitch;

        Holder(@NonNull View itemView) {
            super(itemView);
            timeText = itemView.findViewById(R.id.timeText);
            metaText = itemView.findViewById(R.id.metaText);
            repeatText = itemView.findViewById(R.id.repeatText);
            enabledSwitch = itemView.findViewById(R.id.enabledSwitch);
        }
    }
}
