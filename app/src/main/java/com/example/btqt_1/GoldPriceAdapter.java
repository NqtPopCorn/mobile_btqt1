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
 * Adapter hiển thị danh sách giá vàng trên dashboard.
 * Mỗi item gồm: tên vàng, đơn vị, giá mua vào và giá bán ra.
 */
public class GoldPriceAdapter extends RecyclerView.Adapter<GoldPriceAdapter.GoldPriceViewHolder> {

    private final List<GoldPriceItem> items;
    private final DecimalFormat formatVnd = new DecimalFormat("#,###");

    public GoldPriceAdapter(List<GoldPriceItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public GoldPriceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_gold_price, parent, false);
        return new GoldPriceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GoldPriceViewHolder holder, int position) {
        GoldPriceItem item = items.get(position);

        holder.tvGoldName.setText(item.getName());
        holder.tvGoldUnit.setText("Đơn vị: " + item.getUnit());
        holder.tvBuyPrice.setText(formatVnd.format(item.getBuyPrice()) + " VND");
        holder.tvSellPrice.setText(formatVnd.format(item.getSellPrice()) + " VND");
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** ViewHolder giữ reference tới các TextView của 1 item dashboard. */
    static class GoldPriceViewHolder extends RecyclerView.ViewHolder {
        TextView tvGoldName;
        TextView tvGoldUnit;
        TextView tvBuyPrice;
        TextView tvSellPrice;

        public GoldPriceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvGoldName = itemView.findViewById(R.id.tvGoldName);
            tvGoldUnit = itemView.findViewById(R.id.tvGoldUnit);
            tvBuyPrice = itemView.findViewById(R.id.tvBuyPrice);
            tvSellPrice = itemView.findViewById(R.id.tvSellPrice);
        }
    }
}
