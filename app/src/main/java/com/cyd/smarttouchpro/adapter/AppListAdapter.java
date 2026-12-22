package com.cyd.smarttouchpro.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cyd.smarttouchpro.R;

import java.util.List;

/** Generic adapter for app lists. Works in two modes: plain pick list and hidden app list with remove button. */
public class AppListAdapter extends RecyclerView.Adapter<AppListAdapter.Holder> {

    public interface Listener {
        void onAppClick(int position, AppEntry entry);

        void onAppRemove(int position, AppEntry entry);
    }

    private final List<AppEntry> items;
    private final boolean removable;
    private final Listener listener;

    public AppListAdapter(List<AppEntry> items, boolean removable, Listener listener) {
        this.items = items;
        this.removable = removable;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = removable ? R.layout.layout_app_hide_item : R.layout.layout_app_item;
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new Holder(view, removable);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final AppEntry entry = items.get(position);
        holder.icon.setImageDrawable(entry.icon);
        holder.name.setText(entry.name);
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int pos = holder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onAppClick(pos, items.get(pos));
                }
            }
        });
        if (holder.del != null) {
            holder.del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int pos = holder.getBindingAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION && listener != null) {
                        listener.onAppRemove(pos, items.get(pos));
                    }
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;
        final ImageView del;

        Holder(@NonNull View itemView, boolean removable) {
            super(itemView);
            icon = itemView.findViewById(R.id.app_icon);
            name = itemView.findViewById(R.id.app_name);
            del = removable ? (ImageView) itemView.findViewById(R.id.app_del) : null;
        }
    }
}
