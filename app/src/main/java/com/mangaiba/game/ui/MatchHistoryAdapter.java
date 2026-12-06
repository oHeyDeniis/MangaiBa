package com.mangaiba.game.ui;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.mangaiba.game.R;
import com.mangaiba.game.model.MatchRecord;

import java.util.ArrayList;
import java.util.List;

// Adapter para exibir as partidas no RecyclerView com destaque para o Top 3
public class MatchHistoryAdapter extends RecyclerView.Adapter<MatchHistoryAdapter.MatchViewHolder> {

    private final List<MatchRecord> matchList = new ArrayList<>();
    private boolean highlightTopThree = false;

    public void updateRecords(List<MatchRecord> newRecords, boolean highlightTopThree) {
        this.matchList.clear();
        this.matchList.addAll(newRecords);
        this.highlightTopThree = highlightTopThree;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MatchViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_match_record, parent, false);
        return new MatchViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MatchViewHolder holder, int position) {
        MatchRecord record = matchList.get(position);

        String rankPrefix = highlightTopThree ? "#" + (position + 1) + " - " : "";
        holder.txtPlayerNickname.setText(rankPrefix + record.getPlayerNickname());
        holder.txtMatchDate.setText("Date: " + record.getMatchDate() + " (" + record.getDurationSeconds() + "s)");
        holder.txtScore.setText(record.getScore() + " pts");

        // Destaque visual obrigatório para as 3 maiores pontuações
        if (highlightTopThree && position == 0) {
            holder.cardContainer.setCardBackgroundColor(Color.parseColor("#FFF8E1")); // Ouro suave
            holder.txtBadge.setVisibility(View.VISIBLE);
            holder.txtBadge.setText("1ST PLACE");
        } else if (highlightTopThree && position == 1) {
            holder.cardContainer.setCardBackgroundColor(Color.parseColor("#ECEFF1")); // Prata suave
            holder.txtBadge.setVisibility(View.VISIBLE);
            holder.txtBadge.setText("2ND PLACE");
        } else if (highlightTopThree && position == 2) {
            holder.cardContainer.setCardBackgroundColor(Color.parseColor("#EFEBE9")); // Bronze suave
            holder.txtBadge.setVisibility(View.VISIBLE);
            holder.txtBadge.setText("3RD PLACE");
        } else {
            holder.cardContainer.setCardBackgroundColor(Color.WHITE);
            holder.txtBadge.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return matchList.size();
    }

    static class MatchViewHolder extends RecyclerView.ViewHolder {
        CardView cardContainer;
        TextView txtPlayerNickname;
        TextView txtMatchDate;
        TextView txtScore;
        TextView txtBadge;

        public MatchViewHolder(@NonNull View itemView) {
            super(itemView);
            cardContainer = itemView.findViewById(R.id.cardMatchItem);
            txtPlayerNickname = itemView.findViewById(R.id.txtPlayerNickname);
            txtMatchDate = itemView.findViewById(R.id.txtMatchDate);
            txtScore = itemView.findViewById(R.id.txtScore);
            txtBadge = itemView.findViewById(R.id.txtTopBadge);
        }
    }
}
