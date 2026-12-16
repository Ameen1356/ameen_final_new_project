package am.sh.ameen_final_new_project.viewPkg;

import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

import am.sh.ameen_final_new_project.R;
import am.sh.ameen_final_new_project.model.code_for_project.SearchHistoryManager;

public class HistoryActivity extends AppCompatActivity {

    private LinearLayout layoutHistoryList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_history);

        if (findViewById(R.id.main) != null) {
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        layoutHistoryList = findViewById(R.id.layoutHistoryList);
        MaterialButton btnClearHistory = findViewById(R.id.btnClearHistory);

        btnClearHistory.setOnClickListener(v -> {
            SearchHistoryManager.clearHistory(this);
            Toast.makeText(this, "Search history cleared", Toast.LENGTH_SHORT).show();
            loadHistoryCards();
        });

        loadHistoryCards();
    }

    private void loadHistoryCards() {
        layoutHistoryList.removeAllViews();
        List<String> searches = SearchHistoryManager.getHistory(this);

        if (searches.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("No recent searches yet.");
            tvEmpty.setTextColor(Color.parseColor("#5A6B60"));
            tvEmpty.setTextSize(15f);
            tvEmpty.setPadding(0, dpToPx(24), 0, 0);
            layoutHistoryList.addView(tvEmpty);
            return;
        }

        int dp12 = dpToPx(12);
        int dp16 = dpToPx(16);

        for (int i = 0; i < searches.size(); i++) {
            String query = searches.get(i);

            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 0, dp12);
            card.setLayoutParams(params);
            card.setRadius(dp16);
            card.setCardElevation(dpToPx(2));
            card.setStrokeColor(Color.parseColor("#E2E8F0"));
            card.setStrokeWidth(dpToPx(1));
            card.setCardBackgroundColor(Color.WHITE);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp16, dp16, dp16, dp16);

            TextView tvNumber = new TextView(this);
            tvNumber.setText((i + 1) + ". ");
            tvNumber.setTextColor(Color.parseColor("#2E7D32"));
            tvNumber.setTextSize(16f);
            tvNumber.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView tvQuery = new TextView(this);
            tvQuery.setText(query);
            tvQuery.setTextColor(Color.parseColor("#1B3B2B"));
            tvQuery.setTextSize(16f);

            row.addView(tvNumber);
            row.addView(tvQuery);
            card.addView(row);
            layoutHistoryList.addView(card);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()));
    }
}