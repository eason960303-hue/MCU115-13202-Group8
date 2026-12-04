package com.example.majorcityweather

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class City(
    val chineseName: String,
    val englishName: String,
    val lat: Double,
    val lon: Double,
    var temperature: Double = 0.0,
    var description: String = "載入中...",
    var humidity: Int = 0,
    var windSpeed: Double = 0.0,
    var isLoading: Boolean = true,
    var error: String? = null
)

class MainActivity : AppCompatActivity() {

    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: CityWeatherAdapter

    private val apiKey = "21ffa8d88d332b1a8d58d76ddc128658"

    private val cityList = mutableListOf(
        City("新北市", "New Taipei City", 25.0112, 121.4658),
        City("桃園市", "Taoyuan City", 24.9936, 121.3010),
        City("新竹市", "Hsinchu City", 24.8138, 120.9675),
        City("苗栗縣 (苗栗市)", "Miaoli County", 24.5602, 120.8214),
        City("台中市", "Taichung City", 24.1477, 120.6736),
        City("彰化縣 (彰化市)", "Changhua County", 24.0515, 120.5161),
        City("南投縣 (南投市)", "Nantou County", 23.9099, 120.6841),
        City("雲林縣 (斗六市)", "Yunlin County (Douliu)", 23.7092, 120.5433),
        City("嘉義市", "Chiayi City", 23.4800, 120.4491),
        City("台南市", "Tainan City", 22.9997, 120.2270),
        City("高雄市", "Kaohsiung City", 22.6273, 120.3014),
        City("屏東縣 (屏東市)", "Pingtung County", 22.6761, 120.4879),
        City("宜蘭縣 (宜蘭市)", "Yilan County", 24.7570, 121.7530),
        City("花蓮縣 (花蓮市)", "Hualien County", 23.9871, 121.6010),
        City("台東縣 (台東市)", "Taitung County", 22.7557, 121.1440),
        City("基隆市", "Keelung City", 25.1276, 121.7392),
        City("澎湖縣 (馬公市)", "Penghu County (Magong)", 23.5651, 119.5645),
        City("金門縣 (金城鎮)", "Kinmen County (Jincheng)", 24.4328, 118.3175),
        City("連江縣 (南竿)", "Lianjiang County (Nangan)", 26.1575, 119.9472)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        recyclerView = findViewById(R.id.recyclerViewCities)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = CityWeatherAdapter(cityList)
        recyclerView.adapter = adapter

        swipeRefreshLayout.setOnRefreshListener {
            fetchAllWeather()
        }

        fetchAllWeather()
    }

    private fun fetchAllWeather() {
        swipeRefreshLayout.isRefreshing = true
        lifecycleScope.launch {
            for ((index, city) in cityList.withIndex()) {
                fetchWeatherForCity(city, index)
            }
            swipeRefreshLayout.isRefreshing = false
        }
    }

    private suspend fun fetchWeatherForCity(city: City, index: Int) {
        withContext(Dispatchers.IO) {
            try {
                val urlStr = "https://api.openweathermap.org/data/2.5/weather?lat=${city.lat}&lon=${city.lon}&appid=$apiKey&units=metric&lang=zh_tw"
                val url = URL(urlStr)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 8000
                connection.readTimeout = 8000

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val reader = BufferedReader(InputStreamReader(connection.inputStream))
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        response.append(line)
                    }
                    reader.close()

                    val jsonObject = JSONObject(response.toString())
                    val mainObj = jsonObject.getJSONObject("main")
                    val temp = mainObj.getDouble("temp")
                    val humidity = mainObj.getInt("humidity")

                    val weatherArray = jsonObject.getJSONArray("weather")
                    val weatherObj = weatherArray.getJSONObject(0)
                    val description = weatherObj.getString("description")

                    val windObj = jsonObject.getJSONObject("wind")
                    val windSpeed = windObj.getDouble("speed")

                    city.temperature = temp
                    city.humidity = humidity
                    city.description = description
                    city.windSpeed = windSpeed
                    city.isLoading = false
                    city.error = null
                } else {
                    city.error = "API錯誤 ($responseCode)"
                    city.description = "無法取得氣象資料"
                    city.isLoading = false
                }
            } catch (e: Exception) {
                city.error = e.localizedMessage
                city.description = "連線失敗"
                city.isLoading = false
            }
        }
        withContext(Dispatchers.Main) {
            adapter.notifyItemChanged(index)
        }
    }
}
