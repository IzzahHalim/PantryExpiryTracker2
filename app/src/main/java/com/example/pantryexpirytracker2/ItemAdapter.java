package com.example.pantryexpirytracker2;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ItemViewHolder> {

    public interface OnItemActionListener {
        void onUpdateItem(Item item);
        void onMarkAsUsed(Item item);
        void onMarkAsDiscarded(Item item);
        void onDeleteItem(Item item);
    }

    private Context context;
    private List<Item> itemList;
    private OnItemActionListener listener;

    public ItemAdapter(Context context, List<Item> itemList, OnItemActionListener listener) {
        this.context = context;
        this.itemList = itemList;
        this.listener = listener;
    }

    public void updateList(List<Item> newList) {
        this.itemList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_pantry, parent, false);
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        Item item = itemList.get(position);

        holder.tvItemName.setText(item.getName());
        holder.tvCategoryName.setText(item.getCategoryName() != null ? item.getCategoryName() : "Uncategorized");

        // Papar kuantiti & unit (jika ada unit)
        String unitText = (item.getUnit() != null && !item.getUnit().trim().isEmpty()) ? " " + item.getUnit() : "";
        holder.tvQuantity.setText("Quantity " + item.getQuantity() + unitText);

        // Tukar format paparan tarikh dari YYYY-MM-DD kepada DD.MM.YYYY
        holder.tvExpiryDate.setText(formatDisplayDate(item.getExpiryDate()));

        // Tetapkan warna status & teks "X days left"
        applyExpiryStatus(holder, item.getExpiryDate());

        // Tetapkan ikon mengikut kategori (guna ikon pantry sebagai lalai buat sementara)
        holder.ivItemIcon.setImageResource(getCategoryIcon(item.getCategoryName()));

        // Menu 3 titik (Update / Mark as Used / Mark as Discarded / Delete)
        holder.btnMoreOptions.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(context, holder.btnMoreOptions);
            popup.getMenu().add(0, 1, 0, "Update Item");
            popup.getMenu().add(0, 2, 1, "Mark as Used");
            popup.getMenu().add(0, 3, 2, "Mark as Discarded");
            popup.getMenu().add(0, 4, 3, "Delete Item");

            popup.setOnMenuItemClickListener(menuItem -> {
                switch (menuItem.getItemId()) {
                    case 1:
                        listener.onUpdateItem(item);
                        return true;
                    case 2:
                        listener.onMarkAsUsed(item);
                        return true;
                    case 3:
                        listener.onMarkAsDiscarded(item);
                        return true;
                    case 4:
                        listener.onDeleteItem(item);
                        return true;
                }
                return false;
            });
            popup.show();
        });
    }

    private void applyExpiryStatus(ItemViewHolder holder, String dbDateStr) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        try {
            Date expiryDate = sdf.parse(dbDateStr);
            Calendar todayCal = Calendar.getInstance();
            todayCal.set(Calendar.HOUR_OF_DAY, 0);
            todayCal.set(Calendar.MINUTE, 0);
            todayCal.set(Calendar.SECOND, 0);
            todayCal.set(Calendar.MILLISECOND, 0);

            long diffMillis = expiryDate.getTime() - todayCal.getTimeInMillis();
            long daysLeft = TimeUnit.DAYS.convert(diffMillis, TimeUnit.MILLISECONDS);

            if (daysLeft < 0) {
                // Sudah luput -> Merah
                holder.viewStatusIndicator.setBackgroundColor(ContextCompat.getColor(context, R.color.status_expired));
                holder.tvDaysLeft.setVisibility(View.VISIBLE);
                holder.tvDaysLeft.setText("Expired");
            } else if (daysLeft <= 3) {
                // Hampir luput (0 - 3 hari) -> Oren
                holder.viewStatusIndicator.setBackgroundColor(ContextCompat.getColor(context, R.color.status_soon));
                holder.tvDaysLeft.setVisibility(View.VISIBLE);
                holder.tvDaysLeft.setText(daysLeft == 0 ? "Expires today" : daysLeft + (daysLeft == 1 ? " day left" : " days left"));
            } else {
                // Masih segar -> Hijau
                holder.viewStatusIndicator.setBackgroundColor(ContextCompat.getColor(context, R.color.status_fresh));
                holder.tvDaysLeft.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            holder.viewStatusIndicator.setBackgroundColor(ContextCompat.getColor(context, R.color.status_fresh));
            holder.tvDaysLeft.setVisibility(View.GONE);
        }
    }

    private String formatDisplayDate(String dbDateStr) {
        try {
            SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat displayFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            Date date = dbFormat.parse(dbDateStr);
            return displayFormat.format(date);
        } catch (ParseException e) {
            return dbDateStr;
        }
    }

    private int getCategoryIcon(String categoryName) {
        // Apabila awak sudah masukkan gambar kategori dalam res/drawable,
        // boleh tambah syarat if/else di sini (cth: R.drawable.ic_meat, R.drawable.ic_dairy)
        return R.drawable.pantry;
    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        ImageView ivItemIcon;
        TextView tvItemName, tvDaysLeft, tvCategoryName, tvQuantity, tvExpiryDate;
        View viewStatusIndicator;
        ImageButton btnMoreOptions;

        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            ivItemIcon = itemView.findViewById(R.id.ivItemIcon);
            tvItemName = itemView.findViewById(R.id.tvItemName);
            tvDaysLeft = itemView.findViewById(R.id.tvDaysLeft);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
            tvExpiryDate = itemView.findViewById(R.id.tvExpiryDate);
            viewStatusIndicator = itemView.findViewById(R.id.viewStatusIndicator);
            btnMoreOptions = itemView.findViewById(R.id.btnMoreOptions);
        }
    }
}