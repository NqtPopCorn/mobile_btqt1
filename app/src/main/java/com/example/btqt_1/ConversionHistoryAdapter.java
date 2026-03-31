package com.example.btqt_1;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DecimalFormat;
import java.util.List;

/**
 * Adapter hiển thị lịch sử những lần người dùng đã quy đổi vàng.
 */
public class ConversionHistoryAdapter extends RecyclerView.Adapter<ConversionHistoryAdapter.HistoryViewHolder> {

    private final List<ConversionHistoryItem> items;
    private final DecimalFormat formatNumber = new DecimalFormat("#,###.####");
    private final DecimalFormat formatVnd = new DecimalFormat("#,###");

    public ConversionHistoryAdapter(List<ConversionHistoryItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_conversion_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        ConversionHistoryItem item = items.get(position);

        holder.tvHistoryType.setText(item.getGoldType());
        holder.tvHistoryTime.setText(item.getCreatedAt());
        holder.tvHistoryAmount.setText(
                "Số lượng: " + formatNumber.format(item.getAmount()) + " " + item.getUnit()
        );
        holder.tvHistoryResult.setText(
                "Quy đổi: " + formatVnd.format(item.getResultVnd()) + " VND"
        );
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** ViewHolder giữ reference tới các TextView của 1 item lịch sử. */
    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        TextView tvHistoryType;
        TextView tvHistoryTime;
        TextView tvHistoryAmount;
        TextView tvHistoryResult;

        public HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHistoryType = itemView.findViewById(R.id.tvHistoryType);
            tvHistoryTime = itemView.findViewById(R.id.tvHistoryTime);
            tvHistoryAmount = itemView.findViewById(R.id.tvHistoryAmount);
            tvHistoryResult = itemView.findViewById(R.id.tvHistoryResult);
        }
    }
}
