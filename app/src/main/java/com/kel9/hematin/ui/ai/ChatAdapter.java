package com.kel9.hematin.ui.ai;

import android.graphics.Color;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.kel9.hematin.R;
import com.kel9.hematin.ai.ChatMessage;

import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {

    private final List<ChatMessage> messages = new ArrayList<>();

    public void addMessage(ChatMessage msg) {
        messages.add(msg);
        notifyItemInserted(messages.size() - 1);
    }

    public int getCount() {
        return messages.size();
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false);
        return new ChatViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatMessage m = messages.get(position);
        boolean isUser = m.role == ChatMessage.ROLE_USER;

        holder.root.setGravity(isUser ? Gravity.END : Gravity.START);
        if (isUser) {
            holder.card.setCardBackgroundColor(Color.parseColor("#0F766E"));
            holder.tvBadge.setText("Anda");
            holder.tvBadge.setTextColor(Color.parseColor("#CCFBF1"));
            holder.tvText.setTextColor(Color.WHITE);
        } else {
            holder.card.setCardBackgroundColor(holder.itemView.getContext().getColor(R.color.bg_card));
            holder.tvBadge.setText(m.sourceBadge);
            holder.tvBadge.setTextColor(holder.itemView.getContext().getColor(R.color.emerald_primary));
            holder.tvText.setTextColor(holder.itemView.getContext().getColor(R.color.text_primary));
        }
        holder.tvText.setText(m.message);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {
        final LinearLayout root;
        final MaterialCardView card;
        final TextView tvBadge;
        final TextView tvText;

        ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.row_chat_root);
            card = itemView.findViewById(R.id.card_chat_bubble);
            tvBadge = itemView.findViewById(R.id.tv_chat_badge);
            tvText = itemView.findViewById(R.id.tv_chat_text);
        }
    }
}
