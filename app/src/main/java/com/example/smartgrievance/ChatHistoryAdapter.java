package com.example.smartgrievance;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ChatHistoryAdapter extends RecyclerView.Adapter<ChatHistoryAdapter.ViewHolder> {

    private List<String> chatTitles;
    private OnChatClickListener listener;

    public interface OnChatClickListener {
        void onChatClick(String title);
    }

    public ChatHistoryAdapter(List<String> chatTitles, OnChatClickListener listener) {
        this.chatTitles = chatTitles;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String title = chatTitles.get(position);
        holder.tvTitle.setText(title);
        holder.itemView.setOnClickListener(v -> listener.onChatClick(title));
    }

    @Override
    public int getItemCount() {
        return chatTitles.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvChatTitle);
        }
    }
}