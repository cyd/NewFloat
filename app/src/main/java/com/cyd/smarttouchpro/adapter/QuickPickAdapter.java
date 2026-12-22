package com.cyd.smarttouchpro.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cyd.smarttouchpro.ActionLabels;
import com.cyd.smarttouchpro.R;

import java.util.List;

/** Adapter for the quick setting slot picker (layout_quick_setting_item). */
public class QuickPickAdapter extends RecyclerView.Adapter<QuickPickAdapter.Holder> {

    public interface Listener {
        void onQuickClick(String action);
    }

    private final List<String> actions;
    private final String current;
    private final Listener listener;

    public QuickPickAdapter(List<String> actions, String current, Listener listener) {
        this.actions = actions;
        this.current = current;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.layout_quick_setting_item, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull final Holder holder, int position) {
        final String action = actions.get(position);
        holder.icon.setImageResource(ActionLabels.staticQuickIcon(action));
        holder.name.setText(ActionLabels.quickLabelRes(action));
        holder.selected.setVisibility(action.equals(current) ? View.VISIBLE : View.INVISIBLE);
        holder.row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onQuickClick(action);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return actions.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final View row;
        final ImageView icon;
        final TextView name;
        final ImageView selected;

        Holder(@NonNull View itemView) {
            super(itemView);
            row = itemView.findViewById(R.id.ll_quick_setting);
            icon = itemView.findViewById(R.id.iv_qs_icon);
            name = itemView.findViewById(R.id.tv_qs_name);
            selected = itemView.findViewById(R.id.iv_qs_selected);
        }
    }
}
