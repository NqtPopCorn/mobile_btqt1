package com.example.btqt_1;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.graphics.Typeface;

import com.example.btqt_1.model.MetalPriceApiModel;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String API_KEY = "e7c5d564cab8b6c28408b0910fd6de51";

    private static final String PREFS_NAME = "gold_tracker_prefs";
    private static final String KEY_LAST_SYNC_DATE = "last_sync_date";

    private static final double DEFAULT_SEED_BASE_PRICE = 95_000_000d;

    private TextView tvCurrentPrice, tvResultVnd, tvHistoryPageInfo;
    private TextView tvInitialCost, tvProfitLoss, tvProfitPercent;
    private EditText edtGoldAmount, edtBuyPrice;
    private Spinner spinnerType, spinnerUnit;
    private Button btnConvert, btnPrevHistory, btnNextHistory;

    private RecyclerView rvDashboard;
    private RecyclerView rvHistory;
    private LineChart lineChart;

    private GoldPriceAdapter goldPriceAdapter;
    private ConversionHistoryAdapter historyAdapter;

    private final ArrayList<GoldPriceItem> dashboardList = new ArrayList<>();
    private final ArrayList<ConversionHistoryItem> historyList = new ArrayList<>();
    private final ArrayList<String> xAxisDates = new ArrayList<>();

    private double baseGoldToVndRate = 0.0;
    private String selectedType = "Vàng 24K";
    private String selectedUnit = "Ounce";

    private final DecimalFormat formatVnd = new DecimalFormat("#,###");

    // 3 biến phân trang history
    private static final int HISTORY_PAGE_SIZE = 5;
    private int currentHistoryPage = 1;
    private int totalHistoryPages = 1;

    private MetalPriceApiModel apiModel;
    private GoldHistoryDbHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvCurrentPrice = findViewById(R.id.tvCurrentPrice);
        edtGoldAmount = findViewById(R.id.edtGoldAmount);
        edtBuyPrice = findViewById(R.id.edtBuyPrice);
        tvResultVnd = findViewById(R.id.tvResultVnd);
        tvInitialCost = findViewById(R.id.tvInitialCost);
        tvProfitLoss = findViewById(R.id.tvProfitLoss);
        tvProfitPercent = findViewById(R.id.tvProfitPercent);
        spinnerType = findViewById(R.id.spinnerType);
        spinnerUnit = findViewById(R.id.spinnerUnit);
        btnConvert = findViewById(R.id.btnConvert);
        btnPrevHistory = findViewById(R.id.btnPrevHistory);
        btnNextHistory = findViewById(R.id.btnNextHistory);
        tvHistoryPageInfo = findViewById(R.id.tvHistoryPageInfo);

        rvDashboard = findViewById(R.id.rvDashboard);
        rvHistory = findViewById(R.id.rvHistory);
        lineChart = findViewById(R.id.lineChart);

        apiModel = new MetalPriceApiModel();
        dbHelper = new GoldHistoryDbHelper(this);

        setupSpinners();
        setupChartUI();
        setupDashboardRecycler();
        setupHistoryRecycler();
        setupInputListener();
        setupConvertButton();
        setupHistoryPaging();

        prepareLocalHistory();

        applyLatestLocalPriceToUi();
        loadChartFromLocal();
        loadHistoryPage(1);

        syncLatestPriceIfNeeded();
    }

    private void setupInputListener() {
        edtGoldAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                onInputChange();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        edtBuyPrice.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateProfitLossSection();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupConvertButton() {
        btnConvert.setOnClickListener(v -> saveCurrentCalculationToHistory());
    }

    private void setupSpinners() {
        String[] types = {"Vàng 24K", "Vàng 18K", "Vàng nhẫn", "PNJ", "SJC"};
        String[] units = {"Ounce", "Lượng (Cây)", "Gram"};

        spinnerType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types));
        spinnerUnit.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, units));

        AdapterView.OnItemSelectedListener spinnerListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                onSelectionChange();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };

        spinnerType.setOnItemSelectedListener(spinnerListener);
        spinnerUnit.setOnItemSelectedListener(spinnerListener);
    }

    private void setupChartUI() {
        Description description = new Description();
        description.setText("Biến động 7 ngày");
        lineChart.setDescription(description);

        lineChart.setDrawGridBackground(false);
        lineChart.setTouchEnabled(true);
        lineChart.setDragEnabled(true);
        lineChart.setScaleEnabled(true);
        lineChart.setNoDataText("Chưa có dữ liệu biểu đồ");

        XAxis xAxis = lineChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);

        lineChart.getAxisRight().setEnabled(false);
    }

    private void setupDashboardRecycler() {
        rvDashboard.setLayoutManager(new LinearLayoutManager(this));
        rvDashboard.setNestedScrollingEnabled(false);
        goldPriceAdapter = new GoldPriceAdapter(dashboardList);
        rvDashboard.setAdapter(goldPriceAdapter);
    }

    private void setupHistoryRecycler() {
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setNestedScrollingEnabled(false);
        historyAdapter = new ConversionHistoryAdapter(historyList);
        rvHistory.setAdapter(historyAdapter);
    }

    // 2 hàm phân trang lịch sử
    private void setupHistoryPaging() {
        btnPrevHistory.setOnClickListener(v -> {
            if (currentHistoryPage > 1) {
                loadHistoryPage(currentHistoryPage - 1);
            }
        });

        btnNextHistory.setOnClickListener(v -> {
            if (currentHistoryPage < totalHistoryPages) {
                loadHistoryPage(currentHistoryPage + 1);
            }
        });
    }

    private void prepareLocalHistory() {
        dbHelper.seedSampleDataIfEmpty(DEFAULT_SEED_BASE_PRICE);
    }

    private void syncLatestPriceIfNeeded() {
        String today = getTodayString();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String lastSyncDate = prefs.getString(KEY_LAST_SYNC_DATE, "");

        if (today.equals(lastSyncDate)) {
            return;
        }

        apiModel.fetchLatestGoldPrice(API_KEY, new MetalPriceApiModel.LatestPriceCallback() {
            @Override
            public void onSuccess(double goldToVnd) {
                baseGoldToVndRate = goldToVnd;

                dbHelper.upsertDailyPrice(today, goldToVnd, "api");
                prefs.edit().putString(KEY_LAST_SYNC_DATE, today).apply();

                applyLatestLocalPriceToUi();
                loadChartFromLocal();
            }

            @Override
            public void onError(Throwable t) {
                Toast.makeText(
                        MainActivity.this,
                        "Không lấy được giá mới, đang dùng dữ liệu cục bộ",
                        Toast.LENGTH_SHORT
                ).show();

                applyLatestLocalPriceToUi();
                loadChartFromLocal();
            }
        });
    }

    private void applyLatestLocalPriceToUi() {
        GoldHistoryItem latestItem = dbHelper.getLatestRecord();
        if (latestItem == null) return;

        baseGoldToVndRate = latestItem.getBasePriceVndPerOunce();

        updateCurrentPriceUI();
        onInputChange();
        updateDashboard();
    }

    private void updateDashboard() {
        if (baseGoldToVndRate == 0) return;

        dashboardList.clear();

        double unitPrice = baseGoldToVndRate * getUnitToOunceMultiplier();

        addDashboardItem("Vàng 24K", unitPrice, 1.00, 0.995);
        addDashboardItem("Vàng 18K", unitPrice, 0.75, 0.992);
        addDashboardItem("Vàng nhẫn", unitPrice, 1.01, 0.996);
        addDashboardItem("PNJ", unitPrice, 1.03, 0.994);
        addDashboardItem("SJC", unitPrice, 1.08, 0.993);

        goldPriceAdapter.notifyDataSetChanged();
    }

    private void addDashboardItem(String name, double basePrice, double typeFactor, double buyFactor) {
        double sell = basePrice * typeFactor;
        double buy = sell * buyFactor;

        dashboardList.add(new GoldPriceItem(name, buy, sell, selectedUnit));
    }

    private void onSelectionChange() {
        selectedType = spinnerType.getSelectedItem().toString();
        selectedUnit = spinnerUnit.getSelectedItem().toString();

        updateCurrentPriceUI();
        onInputChange();
        updateDashboard();
        loadChartFromLocal();
    }

    private double getTypeMultiplier() {
        switch (selectedType) {
            case "Vàng 18K":
                return 0.75;
            case "Vàng nhẫn":
                return 1.01;
            case "PNJ":
                return 1.03;
            case "SJC":
                return 1.08;
            default:
                return 1.0;
        }
    }

    private void onInputChange() {
        String amountStr = edtGoldAmount.getText().toString().trim();

        if (amountStr.isEmpty() || baseGoldToVndRate == 0) {
            tvResultVnd.setText("0 VND");
            resetProfitLossSection();
            return;
        }

        try {
            double amountInput = Double.parseDouble(amountStr);
            double resultVnd = calculateResultVnd(amountInput);
            tvResultVnd.setText(formatVnd.format(resultVnd) + " VND");
            updateProfitLossSection();
        } catch (NumberFormatException e) {
            tvResultVnd.setText("Lỗi định dạng");
            resetProfitLossSection();
        }
    }

    private double calculateResultVnd(double amountInput) {
        double amountInOunces = amountInput * getUnitToOunceMultiplier();
        return amountInOunces * baseGoldToVndRate * getTypeMultiplier();
    }

    private void resetProfitLossSection() {
        tvInitialCost.setText("Vốn ban đầu: --");
        tvProfitLoss.setText("Lãi/Lỗ: --");
        tvProfitPercent.setText("Tỷ suất: --");

        tvProfitLoss.setTextColor(Color.parseColor("#444444"));
        tvProfitPercent.setTextColor(Color.parseColor("#444444"));
        tvProfitLoss.setTypeface(null, Typeface.BOLD);
    }

    private void updateProfitLossSection() {
        String amountStr = edtGoldAmount.getText().toString().trim();
        String buyPriceStr = edtBuyPrice.getText().toString().trim();

        if (amountStr.isEmpty() || buyPriceStr.isEmpty() || baseGoldToVndRate == 0) {
            resetProfitLossSection();
            return;
        }

        try {
            double amountInput = Double.parseDouble(amountStr);
            double buyPricePerUnit = Double.parseDouble(buyPriceStr);

            if (amountInput <= 0 || buyPricePerUnit <= 0) {
                resetProfitLossSection();
                return;
            }

            double currentValue = calculateResultVnd(amountInput);
            double initialCost = amountInput * buyPricePerUnit;
            double profitLossValue = currentValue - initialCost;
            double profitPercent = (profitLossValue / initialCost) * 100.0;

            tvInitialCost.setText("Vốn ban đầu: " + formatVnd.format(initialCost) + " VND");

            String profitPrefix = profitLossValue >= 0 ? "+" : "";
            String percentPrefix = profitPercent >= 0 ? "+" : "";

            tvProfitLoss.setText("Lãi/Lỗ: " + profitPrefix + formatVnd.format(profitLossValue) + " VND");
            tvProfitPercent.setText("Tỷ suất: " + percentPrefix + String.format(Locale.US, "%.2f", profitPercent) + "%");

            if (profitLossValue > 0) {
                tvProfitLoss.setTextColor(Color.parseColor("#2E7D32"));
                tvProfitPercent.setTextColor(Color.parseColor("#2E7D32"));
            } else if (profitLossValue < 0) {
                tvProfitLoss.setTextColor(Color.parseColor("#C62828"));
                tvProfitPercent.setTextColor(Color.parseColor("#C62828"));
            } else {
                tvProfitLoss.setTextColor(Color.parseColor("#444444"));
                tvProfitPercent.setTextColor(Color.parseColor("#444444"));
            }

            tvProfitLoss.setTypeface(null, Typeface.BOLD);

        } catch (NumberFormatException e) {
            resetProfitLossSection();
        }
    }

    private void saveCurrentCalculationToHistory() {
        if (baseGoldToVndRate == 0) {
            Toast.makeText(this, "Chưa có dữ liệu giá vàng", Toast.LENGTH_SHORT).show();
            return;
        }

        String amountStr = edtGoldAmount.getText().toString().trim();
        if (amountStr.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập số lượng vàng", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double amountInput = Double.parseDouble(amountStr);
            if (amountInput <= 0) {
                Toast.makeText(this, "Số lượng phải lớn hơn 0", Toast.LENGTH_SHORT).show();
                return;
            }

            double resultVnd = calculateResultVnd(amountInput);
            tvResultVnd.setText(formatVnd.format(resultVnd) + " VND");
            updateProfitLossSection(); 

            dbHelper.insertConversionHistory(
                getCurrentDateTimeString(),
                selectedType,
                selectedUnit,
                amountInput,
                resultVnd
            );

            loadHistoryPage(1);

            Toast.makeText(this, "Đã lưu lịch sử tra cứu", Toast.LENGTH_SHORT).show();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Dữ liệu nhập không hợp lệ", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadHistoryPage(int page) {
        int totalItems = dbHelper.getConversionHistoryCount();

        totalHistoryPages = (int) Math.ceil(totalItems / (double) HISTORY_PAGE_SIZE);
        if (totalHistoryPages <= 0) totalHistoryPages = 1;

        if (page < 1) page = 1;
        if (page > totalHistoryPages) page = totalHistoryPages;

        currentHistoryPage = page;

        int offset = (currentHistoryPage - 1) * HISTORY_PAGE_SIZE;

        historyList.clear();
        historyList.addAll(dbHelper.getConversionHistoriesByPage(HISTORY_PAGE_SIZE, offset));
        historyAdapter.notifyDataSetChanged();

        updateHistoryPagingUi(totalItems);
    }

    private void updateHistoryPagingUi(int totalItems) {
        tvHistoryPageInfo.setText("Trang " + currentHistoryPage + " / " + totalHistoryPages);

        btnPrevHistory.setEnabled(currentHistoryPage > 1);
        btnNextHistory.setEnabled(currentHistoryPage < totalHistoryPages);

        if (totalItems == 0) {
            tvHistoryPageInfo.setText("Chưa có lịch sử");
            btnPrevHistory.setEnabled(false);
            btnNextHistory.setEnabled(false);
        }
    }

    private void updateCurrentPriceUI() {
        if (baseGoldToVndRate == 0) return;

        double pricePerUnitVnd = baseGoldToVndRate
                * getUnitToOunceMultiplier()
                * getTypeMultiplier();

        tvCurrentPrice.setText("Giá (" + selectedType + "): "
                        + formatVnd.format(pricePerUnitVnd)
                        + " VND/" + selectedUnit
        );
    }

    private void loadChartFromLocal() {
        List<GoldHistoryItem> historyPriceList = dbHelper.getLatest7DaysAsc();

        if (historyPriceList == null || historyPriceList.isEmpty()) {
            lineChart.clear();
            lineChart.invalidate();
            return;
        }

        ArrayList<Entry> entries = new ArrayList<>();
        xAxisDates.clear();

        SimpleDateFormat sdfInput = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat sdfOutput = new SimpleDateFormat("dd/MM", Locale.US);

        for (int i = 0; i < historyPriceList.size(); i++) {
            GoldHistoryItem item = historyPriceList.get(i);

            double finalPrice = item.getBasePriceVndPerOunce()
                    * getUnitToOunceMultiplier()
                    * getTypeMultiplier();

            entries.add(new Entry(i, (float) finalPrice));

            try {
                Date date = sdfInput.parse(item.getDate());
                xAxisDates.add(sdfOutput.format(date));
            } catch (Exception e) {
                xAxisDates.add(item.getDate());
            }
        }

        if (entries.isEmpty()) {
            lineChart.clear();
            lineChart.invalidate();
            return;
        }

        XAxis xAxis = lineChart.getXAxis();
        xAxis.setGranularity(1f);
        xAxis.setLabelCount(xAxisDates.size(), true);
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int i = (int) value;
                return (i >= 0 && i < xAxisDates.size()) ? xAxisDates.get(i) : "";
            }
        });

        LineDataSet dataSet = new LineDataSet(
            entries,
            "Lịch sử giá " + selectedType + " (VND/" + selectedUnit + ")"
        );
        dataSet.setColor(Color.parseColor("#6A529D"));
        dataSet.setCircleColor(Color.parseColor("#FFB300"));
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawValues(false);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        lineChart.setData(new LineData(dataSet));
        lineChart.getDescription().setText("Giá 7 ngày gần nhất (" + selectedType + ")");
        lineChart.animateX(800);
        lineChart.invalidate();
    }

    private double getUnitToOunceMultiplier() {
        switch (selectedUnit) {
            case "Lượng (Cây)":
                return 1.20565;
            case "Gram":
                return 1.0 / 31.1035;
            default:
                return 1.0;
        }
    }

    private String getTodayString() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private String getCurrentDateTimeString() {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}