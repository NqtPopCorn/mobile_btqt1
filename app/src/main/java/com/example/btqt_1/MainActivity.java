package com.example.btqt_1;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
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

/**
 * Màn hình chính của ứng dụng Gold Tracker.
 *
 * Chức năng chính:
 * 1. Lấy giá vàng mới nhất từ API (chỉ 1 lần mỗi ngày).
 * 2. Quy đổi số lượng vàng sang tiền VND.
 * 3. Hiển thị dashboard giá mua/bán của nhiều loại vàng.
 * 4. Vẽ biểu đồ 7 ngày từ dữ liệu cục bộ.
 * 5. Lưu lịch sử tra cứu và phân trang lịch sử.
 * 6. Mô phỏng lãi/lỗ dựa trên giá mua ban đầu của người dùng.
 */
public class MainActivity extends AppCompatActivity {

    /** API key dùng để gọi MetalPriceAPI. */
    private static final String API_KEY = "e7c5d564cab8b6c28408b0910fd6de51";

    /** Tên file SharedPreferences để lưu ngày đã đồng bộ gần nhất. */
    private static final String PREFS_NAME = "gold_tracker_prefs";

    /** Key lưu ngày cuối cùng đã sync giá từ API. */
    private static final String KEY_LAST_SYNC_DATE = "last_sync_date";

    /** Giá mẫu dùng để seed dữ liệu biểu đồ khi máy chưa có bản ghi nào. */
    private static final double DEFAULT_SEED_BASE_PRICE = 95_000_000d;

    /** Mỗi trang lịch sử hiển thị 5 bản ghi. */
    private static final int HISTORY_PAGE_SIZE = 5;

    // ===== View hiển thị dữ liệu chính =====
    private TextView tvCurrentPrice;
    private TextView tvResultVnd;
    private TextView tvInitialCost;
    private TextView tvProfitLoss;
    private TextView tvProfitPercent;
    private TextView tvHistoryPageInfo;

    // ===== Input người dùng =====
    private EditText edtGoldAmount;
    private EditText edtBuyPrice;
    private Spinner spinnerType;
    private Spinner spinnerUnit;
    private Button btnConvert;
    private Button btnPrevHistory;
    private Button btnNextHistory;

    // ===== Danh sách và biểu đồ =====
    private RecyclerView rvDashboard;
    private RecyclerView rvHistory;
    private LineChart lineChart;

    // ===== Adapter cho RecyclerView =====
    private GoldPriceAdapter goldPriceAdapter;
    private ConversionHistoryAdapter historyAdapter;

    // ===== Dữ liệu dùng cho RecyclerView và biểu đồ =====
    private final ArrayList<GoldPriceItem> dashboardList = new ArrayList<>();
    private final ArrayList<ConversionHistoryItem> historyList = new ArrayList<>();
    private final ArrayList<String> xAxisDates = new ArrayList<>();

    /** Giá vàng cơ sở hiện tại, tính theo VND / ounce. */
    private double baseGoldToVndRate = 0.0;

    /** Loại vàng đang được chọn trên Spinner. */
    private String selectedType = "Vàng 24K";

    /** Đơn vị vàng đang được chọn trên Spinner. */
    private String selectedUnit = "Ounce";

    /** Formatter để hiển thị tiền có dấu phẩy. */
    private final DecimalFormat formatVnd = new DecimalFormat("#,###");

    /** Trang lịch sử hiện tại. */
    private int currentHistoryPage = 1;

    /** Tổng số trang lịch sử hiện có. */
    private int totalHistoryPages = 1;

    /** Lớp gọi API latest price. */
    private MetalPriceApiModel apiModel;

    /** SQLite helper để lưu dữ liệu biểu đồ và lịch sử tra cứu. */
    private GoldHistoryDbHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        initDependencies();

        setupSpinners();
        setupChartUI();
        setupDashboardRecycler();
        setupHistoryRecycler();
        setupInputListener();
        setupConvertButton();
        setupHistoryPaging();

        // Seed dữ liệu mẫu nếu DB đang rỗng để biểu đồ hiển thị ngay từ lần đầu chạy.
        prepareLocalHistory();

        // Tải dữ liệu cục bộ lên giao diện trước để app phản hồi nhanh.
        applyLatestLocalPriceToUi();
        loadChartFromLocal();
        loadHistoryPage(1);

        // Sau cùng mới thử gọi API lấy giá hôm nay nếu cần.
        syncLatestPriceIfNeeded();
    }

    /** Ánh xạ toàn bộ view trong layout sang biến Java. */
    private void initViews() {
        tvCurrentPrice = findViewById(R.id.tvCurrentPrice);
        tvResultVnd = findViewById(R.id.tvResultVnd);
        tvInitialCost = findViewById(R.id.tvInitialCost);
        tvProfitLoss = findViewById(R.id.tvProfitLoss);
        tvProfitPercent = findViewById(R.id.tvProfitPercent);
        tvHistoryPageInfo = findViewById(R.id.tvHistoryPageInfo);

        edtGoldAmount = findViewById(R.id.edtGoldAmount);
        edtBuyPrice = findViewById(R.id.edtBuyPrice);
        spinnerType = findViewById(R.id.spinnerType);
        spinnerUnit = findViewById(R.id.spinnerUnit);
        btnConvert = findViewById(R.id.btnConvert);
        btnPrevHistory = findViewById(R.id.btnPrevHistory);
        btnNextHistory = findViewById(R.id.btnNextHistory);

        rvDashboard = findViewById(R.id.rvDashboard);
        rvHistory = findViewById(R.id.rvHistory);
        lineChart = findViewById(R.id.lineChart);
    }

    /** Khởi tạo model gọi API và database helper. */
    private void initDependencies() {
        apiModel = new MetalPriceApiModel();
        dbHelper = new GoldHistoryDbHelper(this);
    }

    /**
     * Khi người dùng thay đổi số lượng hoặc giá mua ban đầu,
     * app sẽ tính lại kết quả ngay.
     */
    private void setupInputListener() {
        edtGoldAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                onInputChange();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        edtBuyPrice.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateProfitLossSection();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    /** Nút xem kết quả đồng thời lưu lịch sử tra cứu vào database. */
    private void setupConvertButton() {
        btnConvert.setOnClickListener(v -> saveCurrentCalculationToHistory());
    }

    /**
     * Spinner cho phép chọn loại vàng và đơn vị vàng.
     * Mỗi lần đổi lựa chọn, toàn bộ giao diện sẽ cập nhật theo giá trị mới.
     */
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
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        spinnerType.setOnItemSelectedListener(spinnerListener);
        spinnerUnit.setOnItemSelectedListener(spinnerListener);
    }

    /** Cấu hình giao diện cho biểu đồ đường. */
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

    /** Khởi tạo RecyclerView cho bảng giá trực tuyến. */
    private void setupDashboardRecycler() {
        rvDashboard.setLayoutManager(new LinearLayoutManager(this));
        rvDashboard.setNestedScrollingEnabled(false);

        goldPriceAdapter = new GoldPriceAdapter(dashboardList);
        rvDashboard.setAdapter(goldPriceAdapter);
    }

    /** Khởi tạo RecyclerView cho lịch sử tra cứu. */
    private void setupHistoryRecycler() {
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setNestedScrollingEnabled(false);

        historyAdapter = new ConversionHistoryAdapter(historyList);
        rvHistory.setAdapter(historyAdapter);
    }

    /** Nút trước/sau dùng để phân trang lịch sử tra cứu. */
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

    /** Tạo dữ liệu giá mẫu trong DB nếu lần đầu cài app chưa có dữ liệu. */
    private void prepareLocalHistory() {
        dbHelper.seedSampleDataIfEmpty(DEFAULT_SEED_BASE_PRICE);
    }

    /**
     * Chỉ gọi API latest đúng 1 lần trong ngày.
     * Nếu hôm nay đã sync rồi thì dùng dữ liệu local, không tốn thêm request.
     */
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

                // Lưu giá hôm nay vào DB.
                dbHelper.upsertDailyPrice(today, goldToVnd, "api");

                // Đánh dấu hôm nay đã sync.
                prefs.edit().putString(KEY_LAST_SYNC_DATE, today).apply();

                // Nạp lại UI theo dữ liệu mới.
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

    /**
     * Lấy bản ghi giá mới nhất trong SQLite rồi áp lên giao diện.
     * Đây là dữ liệu gốc để converter, dashboard và chart sử dụng.
     */
    private void applyLatestLocalPriceToUi() {
        GoldHistoryItem latestItem = dbHelper.getLatestRecord();
        if (latestItem == null) {
            return;
        }

        baseGoldToVndRate = latestItem.getBasePriceVndPerOunce();

        updateCurrentPriceUI();
        onInputChange();
        updateDashboard();
    }

    /**
     * Tạo danh sách giá mua/bán cho các loại vàng để đổ vào RecyclerView.
     * Giá các loại được mô phỏng theo hệ số nhân từ giá cơ sở.
     */
    private void updateDashboard() {
        if (baseGoldToVndRate == 0) {
            return;
        }

        dashboardList.clear();

        // Quy đổi giá cơ sở sang đúng đơn vị người dùng đang chọn.
        double unitPrice = baseGoldToVndRate * getUnitToOunceMultiplier();

        addDashboardItem("Vàng 24K", unitPrice, 1.00, 0.995);
        addDashboardItem("Vàng 18K", unitPrice, 0.75, 0.992);
        addDashboardItem("Vàng nhẫn", unitPrice, 1.01, 0.996);
        addDashboardItem("PNJ", unitPrice, 1.03, 0.994);
        addDashboardItem("SJC", unitPrice, 1.08, 0.993);

        goldPriceAdapter.notifyDataSetChanged();
    }

    /**
     * Tạo một dòng giá trong dashboard.
     * - typeFactor: hệ số mô phỏng theo từng loại vàng
     * - buyFactor: hệ số giá mua vào thấp hơn giá bán ra
     */
    private void addDashboardItem(String name, double basePrice, double typeFactor, double buyFactor) {
        double sell = basePrice * typeFactor;
        double buy = sell * buyFactor;

        dashboardList.add(new GoldPriceItem(name, buy, sell, selectedUnit));
    }

    /** Mỗi lần đổi loại vàng hoặc đơn vị, toàn bộ phần hiển thị được tính lại. */
    private void onSelectionChange() {
        selectedType = spinnerType.getSelectedItem().toString();
        selectedUnit = spinnerUnit.getSelectedItem().toString();

        updateCurrentPriceUI();
        onInputChange();
        updateDashboard();
        loadChartFromLocal();
    }

    /**
     * Hệ số quy đổi mô phỏng giữa các loại vàng.
     * Giá 24K được xem là mốc chuẩn = 1.0.
     */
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

    /**
     * Hàm được gọi mỗi khi input thay đổi.
     * Nhiệm vụ: tính kết quả quy đổi và phần mô phỏng lãi/lỗ.
     */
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

    /**
     * Tính số tiền hiện tại của lượng vàng người dùng đang nhập.
     *
     * Công thức:
     * amountInput -> quy về ounce -> nhân giá cơ sở -> nhân hệ số loại vàng.
     */
    private double calculateResultVnd(double amountInput) {
        double amountInOunces = amountInput * getUnitToOunceMultiplier();
        return amountInOunces * baseGoldToVndRate * getTypeMultiplier();
    }

    /** Reset phần lãi/lỗ khi input chưa hợp lệ hoặc còn thiếu dữ liệu. */
    private void resetProfitLossSection() {
        tvInitialCost.setText("Vốn ban đầu: --");
        tvProfitLoss.setText("Lãi/Lỗ: --");
        tvProfitPercent.setText("Tỷ suất: --");

        tvProfitLoss.setTextColor(Color.parseColor("#444444"));
        tvProfitPercent.setTextColor(Color.parseColor("#444444"));
        tvProfitLoss.setTypeface(null, Typeface.BOLD);
    }

    /**
     * Tính mô phỏng lãi/lỗ.
     *
     * - currentValue: giá trị hiện tại của số vàng đang có
     * - initialCost: vốn ban đầu = số lượng * giá mua / 1 đơn vị
     * - profitLossValue: lời hoặc lỗ
     * - profitPercent: tỷ suất % lời/lỗ
     */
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
            tvProfitPercent.setText(
                    "Tỷ suất: " + percentPrefix + String.format(Locale.US, "%.2f", profitPercent) + "%"
            );

            // Màu xanh nếu lãi, đỏ nếu lỗ.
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

    /**
     * Lưu một lần tra cứu vào lịch sử.
     * Chỉ lưu khi số lượng hợp lệ và đã có dữ liệu giá vàng.
     */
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

            // Sau khi thêm bản ghi mới, quay về trang 1 để thấy bản ghi mới nhất.
            loadHistoryPage(1);

            Toast.makeText(this, "Đã lưu lịch sử tra cứu", Toast.LENGTH_SHORT).show();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Dữ liệu nhập không hợp lệ", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Tải dữ liệu lịch sử theo từng trang.
     * Ví dụ page = 1 -> lấy 5 dòng mới nhất.
     */
    private void loadHistoryPage(int page) {
        int totalItems = dbHelper.getConversionHistoryCount();

        totalHistoryPages = (int) Math.ceil(totalItems / (double) HISTORY_PAGE_SIZE);
        if (totalHistoryPages <= 0) {
            totalHistoryPages = 1;
        }

        if (page < 1) {
            page = 1;
        }
        if (page > totalHistoryPages) {
            page = totalHistoryPages;
        }

        currentHistoryPage = page;
        int offset = (currentHistoryPage - 1) * HISTORY_PAGE_SIZE;

        historyList.clear();
        historyList.addAll(dbHelper.getConversionHistoriesByPage(HISTORY_PAGE_SIZE, offset));
        historyAdapter.notifyDataSetChanged();

        updateHistoryPagingUi(totalItems);
    }

    /** Cập nhật chữ “Trang x / y” và trạng thái enable của 2 nút trước/sau. */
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

    /** Hiển thị giá hiện tại của loại vàng + đơn vị đang chọn. */
    private void updateCurrentPriceUI() {
        if (baseGoldToVndRate == 0) {
            return;
        }

        double pricePerUnitVnd = baseGoldToVndRate
                * getUnitToOunceMultiplier()
                * getTypeMultiplier();

        tvCurrentPrice.setText(
                "Giá (" + selectedType + "): "
                        + formatVnd.format(pricePerUnitVnd)
                        + " VND/" + selectedUnit
        );
    }

    /**
     * Biểu đồ không lấy historical API nữa.
     * Thay vào đó, đọc 7 giá gần nhất từ SQLite để tiết kiệm request free plan.
     */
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
                int index = (int) value;
                return (index >= 0 && index < xAxisDates.size()) ? xAxisDates.get(index) : "";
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

    /**
     * Quy đổi từ đơn vị đang chọn về ounce.
     * - Ounce: hệ số 1
     * - Lượng: ~1.20565 ounce
     * - Gram: 1 / 31.1035 ounce
     */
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

    /** Trả về ngày hôm nay theo format yyyy-MM-dd để lưu DB / SharedPreferences. */
    private String getTodayString() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    /** Trả về thời gian hiện tại để ghi vào lịch sử tra cứu. */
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
