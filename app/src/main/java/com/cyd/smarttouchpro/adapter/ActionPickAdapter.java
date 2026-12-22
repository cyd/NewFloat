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

/** Adapter for the gesture action picker (layout_function_item). */
public class ActionPickAdapter extends RecyclerView.Adapter<ActionPickAdapter.Holder> {

    public interface Listener {
        void onActionClick(String action);
    }

    private final List<String> actions;
    private final String current;
    private final Listener listener;

    public ActionPickAdapter(List<String> actions, String current, Listener listener) {
        this.actions = actions;
        this.current = current;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.layout_function_item, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull final Holder holder, int position) {
        final String action = actions.get(position);
        holder.desc.setText(ActionLabels.pickerLabelRes(action));
        holder.selected.setVisibility(action.equals(current) ? View.VISIBLE : View.INVISIBLE);
        holder.row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onActionClick(action);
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
        final TextView desc;
        final ImageView selected;

        Holder(@NonNull View itemView) {
            super(itemView);
            row = itemView.findViewById(R.id.ll_function);
            desc = itemView.findViewById(R.id.tv_function_desc);
            selected = itemView.findViewById(R.id.iv_function_selected);
        }
    }
}
