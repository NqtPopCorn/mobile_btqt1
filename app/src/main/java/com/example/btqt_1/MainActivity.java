package com.example.btqt_1;

import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.btqt_1.model.MetalPriceResponse;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.example.btqt_1.model.TimeframeResponse;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;

public class MainActivity extends AppCompatActivity {

  private TextView tvCurrentPrice, tvResultVnd;
  private EditText edtGoldAmount;
  private Spinner spinnerCurrency, spinnerGoldType, spinnerUnit;

  // Tỷ giá gốc từ API (Vàng Thế Giới)
  private double baseGoldToVndRate = 0.0;
  private double baseGoldToUsdRate = 0.0;

  // Các lựa chọn hiện tại
  private String selectedCurrency = "VND";
  private String selectedType = "Vàng Thế Giới";
  private String selectedUnit = "Ounce";

  private DecimalFormat formatVnd = new DecimalFormat("#,###");
  private DecimalFormat formatUsd = new DecimalFormat("#,###.##");

  private LineChart lineChart;
  private TreeMap<String, Map<String, Double>> historicalData = new TreeMap<>();
  private ArrayList<String> xAxisDates = new ArrayList<>();
  private final String API_KEY  = "91f5c2ff0862934e4c203e3b277c8f6f";

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_main);

    tvCurrentPrice = findViewById(R.id.tvCurrentPrice);
    edtGoldAmount = findViewById(R.id.edtGoldAmount);
    tvResultVnd = findViewById(R.id.tvResultVnd);

    spinnerCurrency = findViewById(R.id.spinnerCurrency);
    spinnerGoldType = findViewById(R.id.spinnerGoldType);
    spinnerUnit = findViewById(R.id.spinnerUnit);

    setupSpinners();
    fetchLatestGoldPrice();

    edtGoldAmount.addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      @Override
      public void onTextChanged(CharSequence s, int start, int before, int count) {
        calculateAndDisplayResult(s.toString());
      }
      @Override
      public void afterTextChanged(Editable s) {}
    });

    lineChart = findViewById(R.id.lineChart); // Ánh xạ view

    setupSpinners();
    setupChartUI();
    fetchLatestGoldPrice();
    fetchHistoricalData();
  }

  private void setupSpinners() {
    // Cài đặt Adapter cho từng Spinner
    String[] currencies = {"VND", "USD"};
    String[] goldTypes = {"Vàng Thế Giới", "Vàng SJC", "Vàng Nhẫn/PNJ"};
    String[] units = {"Ounce", "Lượng (Cây)", "Gram"};

    spinnerCurrency.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, currencies));
    spinnerGoldType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, goldTypes));
    spinnerUnit.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, units));

    // Hàm chung xử lý sự kiện khi chọn bất kỳ Spinner nào
    AdapterView.OnItemSelectedListener spinnerListener = new AdapterView.OnItemSelectedListener() {
      @Override
      public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
        selectedCurrency = spinnerCurrency.getSelectedItem().toString();
        selectedType = spinnerGoldType.getSelectedItem().toString();
        selectedUnit = spinnerUnit.getSelectedItem().toString();

        updateCurrentPriceUI();
        calculateAndDisplayResult(edtGoldAmount.getText().toString());

        // VẼ LẠI BIỂU ĐỒ KHI ĐỔI ĐƠN VỊ
        drawRealChart();
      }
      @Override
      public void onNothingSelected(AdapterView<?> parent) {}
    };

    spinnerCurrency.setOnItemSelectedListener(spinnerListener);
    spinnerGoldType.setOnItemSelectedListener(spinnerListener);
    spinnerUnit.setOnItemSelectedListener(spinnerListener);
  }

  private void setupChartUI() {
    Description description = new Description();
    description.setText("Biến động 5 ngày"); // Đổi thành 5 ngày
    lineChart.setDescription(description);

    lineChart.setDrawGridBackground(false);
    lineChart.setTouchEnabled(true);
    lineChart.setDragEnabled(true);
    lineChart.setScaleEnabled(true);

    XAxis xAxis = lineChart.getXAxis();
    xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
    xAxis.setDrawGridLines(false);
    xAxis.setGranularity(1f);

    lineChart.getAxisRight().setEnabled(false);
  }

  private void fetchLatestGoldPrice() {
    MetalPriceApiService apiService = RetrofitClient.getClient().create(MetalPriceApiService.class);

    apiService.getLatestPrices(API_KEY , "USD", "XAU,VND").enqueue(new Callback<MetalPriceResponse>() {
      @Override
      public void onResponse(@NonNull Call<MetalPriceResponse> call, @NonNull Response<MetalPriceResponse> response) {
        Log.d("check", "check1");
        if (response.isSuccessful() && response.body() != null) {
          Log.d("check", "check2");
          Map<String, Double> rates = response.body().getRates();
          if(rates.containsKey("XAU") && rates.containsKey("VND")) {
            double xauRate = rates.get("XAU");
            double vndRate = rates.get("VND");

            baseGoldToUsdRate = 1 / xauRate;
            baseGoldToVndRate = baseGoldToUsdRate * vndRate;

            updateCurrentPriceUI();
            calculateAndDisplayResult(edtGoldAmount.getText().toString());
          }
        }
      }
      @Override
      public void onFailure(Call<MetalPriceResponse> call, Throwable t) {
        Toast.makeText(MainActivity.this, "Lỗi mạng!", Toast.LENGTH_SHORT).show();
      }
    });
  }

  // Lấy hệ số giá dựa trên loại vàng (Mô phỏng)
  private double getTypeMultiplier() {
    switch (selectedType) {
      case "Vàng SJC": return 1.15; // Giả sử SJC cao hơn TG 15%
      case "Vàng Nhẫn/PNJ": return 1.05; // Giả sử cao hơn TG 5%
      default: return 1.0; // Vàng thế giới
    }
  }

  // Lấy hệ số quy đổi về Ounce
  private double getUnitToOunceMultiplier() {
    switch (selectedUnit) {
      case "Lượng (Cây)": return 1.20565; // 1 Lượng = 1.20565 Ounce
      case "Gram": return 1.0 / 31.1035;  // 1 Ounce = 31.1035 Gram
      default: return 1.0; // Ounce
    }
  }

  private void updateCurrentPriceUI() {
    if (baseGoldToUsdRate == 0) return;

    double pricePerUnitUsd = baseGoldToUsdRate * getTypeMultiplier() * getUnitToOunceMultiplier();
    double pricePerUnitVnd = baseGoldToVndRate * getTypeMultiplier() * getUnitToOunceMultiplier();

    // XÓA BỎ 2 DÒNG loadChartData() Ở ĐÂY
    if (selectedCurrency.equals("VND")) {
      tvCurrentPrice.setText("Giá (" + selectedType + "): " + formatVnd.format(pricePerUnitVnd) + " VND/" + selectedUnit);
    } else {
      tvCurrentPrice.setText("Giá (" + selectedType + "): " + formatUsd.format(pricePerUnitUsd) + " USD/" + selectedUnit);
    }
  }

  private void calculateAndDisplayResult(String amountStr) {
    if (amountStr.isEmpty() || baseGoldToUsdRate == 0) {
      tvResultVnd.setText("0 " + selectedCurrency);
      return;
    }

    try {
      double amountInput = Double.parseDouble(amountStr);

      // Bước 1: Quy đổi số lượng nhập vào về Ounce
      double amountInOunces = amountInput * getUnitToOunceMultiplier();

      // Bước 2: Nhân với hệ số chênh lệch của loại vàng (SJC/PNJ)
      double effectiveOunces = amountInOunces * getTypeMultiplier();

      // Bước 3: Tính tiền
      if (selectedCurrency.equals("VND")) {
        double resultVnd = effectiveOunces * baseGoldToVndRate;
        tvResultVnd.setText(formatVnd.format(resultVnd) + " VND");
      } else {
        double resultUsd = effectiveOunces * baseGoldToUsdRate;
        tvResultVnd.setText(formatUsd.format(resultUsd) + " USD");
      }
    } catch (NumberFormatException e) {
      tvResultVnd.setText("Lỗi định dạng");
    }
  }

  private void fetchHistoricalData() {
    MetalPriceApiService apiService = RetrofitClient.getClient().create(MetalPriceApiService.class);

    // BẮT BUỘC dùng yyyy-MM-dd cho API
    SimpleDateFormat sdfApi = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    Calendar calendar = Calendar.getInstance();
    String endDate = sdfApi.format(calendar.getTime()); // Hôm nay

    // Lùi 4 ngày (Tổng cộng là 5 ngày: -4, -3, -2, -1, 0)
    calendar.add(Calendar.DAY_OF_YEAR, -4);
    String startDate = sdfApi.format(calendar.getTime());

    // CHỈ GỌI "XAU" THEO LUẬT FREE PLAN
    apiService.getTimeframePrices(API_KEY , startDate, endDate, "USD", "XAU").enqueue(new Callback<TimeframeResponse>() {
      @Override
      public void onResponse(Call<TimeframeResponse> call, Response<TimeframeResponse> response) {
        if (response.isSuccessful() && response.body() != null) {
          Map<String, Map<String, Double>> rawRates = response.body().getRates();
          if (rawRates != null) {
            historicalData.clear();
            historicalData.putAll(rawRates);
            drawRealChart();
          }
        }
      }
      @Override
      public void onFailure(Call<TimeframeResponse> call, Throwable t) {
        Toast.makeText(MainActivity.this, "Lỗi tải dữ liệu biểu đồ", Toast.LENGTH_SHORT).show();
      }
    });
  }

  private void drawRealChart() {
    if (historicalData.isEmpty()) return;

    ArrayList<Entry> entries = new ArrayList<>();
    xAxisDates.clear();

    int index = 0;
    SimpleDateFormat sdfInput = new SimpleDateFormat("yyyy-MM-dd", Locale.US); // Sửa lại đúng format input
    SimpleDateFormat sdfOutput = new SimpleDateFormat("dd/MM", Locale.US);

    // Tính tỷ giá USD -> VNĐ hiện tại (từ hàm fetchLatestGoldPrice)
    double currentVndToUsdRate = 25000; // Giá trị mặc định đề phòng lỗi
    if (baseGoldToUsdRate != 0) {
      currentVndToUsdRate = baseGoldToVndRate / baseGoldToUsdRate;
    }

    for (Map.Entry<String, Map<String, Double>> dayEntry : historicalData.entrySet()) {
      String dateStr = dayEntry.getKey();
      Map<String, Double> rates = dayEntry.getValue();

      try {
        Date date = sdfInput.parse(dateStr);
        xAxisDates.add(sdfOutput.format(date));
      } catch (Exception e) {
        xAxisDates.add(dateStr);
      }

      // Chỉ check XAU vì API gói free chỉ trả về XAU
      if (rates.containsKey("XAU")) {
        double xauRate = rates.get("XAU");

        double baseToUsd = 1 / xauRate;
        // Tận dụng tỷ giá VNĐ hiện tại để tính giá quá khứ
        double baseToVnd = baseToUsd * currentVndToUsdRate;

        double priceUsd = baseToUsd * getTypeMultiplier() * getUnitToOunceMultiplier();
        double priceVnd = baseToVnd * getTypeMultiplier() * getUnitToOunceMultiplier();

        float chartValue = selectedCurrency.equals("VND") ? (float) priceVnd : (float) priceUsd;
        entries.add(new Entry(index, chartValue));
        index++;
      }
    }

    XAxis xAxis = lineChart.getXAxis();
    xAxis.setValueFormatter(new ValueFormatter() {
      @Override
      public String getFormattedValue(float value) {
        int i = (int) value;
        if (i >= 0 && i < xAxisDates.size()) return xAxisDates.get(i);
        return "";
      }
    });

    LineDataSet dataSet = new LineDataSet(entries, "Lịch sử giá (" + selectedCurrency + ")");
    dataSet.setColor(Color.parseColor("#6A529D"));
    dataSet.setCircleColor(Color.parseColor("#FFB300"));
    dataSet.setLineWidth(2f);
    dataSet.setCircleRadius(4f);
    dataSet.setDrawValues(false);
    dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

    LineData lineData = new LineData(dataSet);
    lineChart.setData(lineData);
    lineChart.getDescription().setText("Giá 5 ngày qua (" + selectedType + ")"); // Đổi thành 5 ngày
    lineChart.animateX(800);
    lineChart.invalidate();
  }
}