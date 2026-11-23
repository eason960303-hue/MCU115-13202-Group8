package com.example.usedcardealersvehicledatabase

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.usedcardealersvehicledatabase.data.AppDatabase
import com.example.usedcardealersvehicledatabase.data.UsedCar
import com.example.usedcardealersvehicledatabase.databinding.ActivityMainBinding
import com.example.usedcardealersvehicledatabase.databinding.DialogCarBinding
import com.example.usedcardealersvehicledatabase.repository.UsedCarRepository
import com.example.usedcardealersvehicledatabase.ui.UsedCarAdapter
import com.example.usedcardealersvehicledatabase.viewmodel.UsedCarViewModel
import com.example.usedcardealersvehicledatabase.viewmodel.UsedCarViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.NumberFormat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: UsedCarAdapter

    private val viewModel: UsedCarViewModel by viewModels {
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = UsedCarRepository(database.usedCarDao())
        UsedCarViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 設定 Edge-to-Edge window insets
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupRecyclerView()
        setupSearch()
        setupListeners()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = UsedCarAdapter(
            onEditClick = { car -> showEditCarDialog(car) },
            onDeleteClick = { car -> showDeleteConfirmationDialog(car) }
        )
        binding.rvCars.layoutManager = LinearLayoutManager(this)
        binding.rvCars.adapter = adapter
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString().orEmpty())
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupListeners() {
        binding.fabAddCar.setOnClickListener {
            showAddCarDialog()
        }
    }

    private fun observeViewModel() {
        // 觀察車輛資料列表
        viewModel.carList.observe(this) { cars ->
            adapter.submitList(cars)

            // 更新統計卡片與空狀態
            if (cars.isNullOrEmpty()) {
                binding.layoutEmpty.visibility = View.VISIBLE
                binding.rvCars.visibility = View.GONE
                binding.tvTotalCount.text = "車輛總數：0 輛"
                binding.tvTotalValue.text = "庫存總值：NT$ 0"
            } else {
                binding.layoutEmpty.visibility = View.GONE
                binding.rvCars.visibility = View.VISIBLE
                binding.tvTotalCount.text = "車輛總數：${cars.size} 輛"

                val totalValue = cars.sumOf { it.price }
                val formatter = NumberFormat.getCurrencyInstance(Locale.TAIWAN)
                formatter.maximumFractionDigits = 0
                binding.tvTotalValue.text = "庫存總值：${formatter.format(totalValue)}"
            }
        }

        // 觀察操作結果 (新增、修改、刪除)
        viewModel.operationStatus.observe(this) { result ->
            when (result) {
                is UsedCarViewModel.OperationResult.Success -> {
                    Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show()
                }

                is UsedCarViewModel.OperationResult.Error -> {
                    // 主鍵重複或驗證錯誤時跳出 Dialog 提示
                    MaterialAlertDialogBuilder(this)
                        .setTitle("操作提示")
                        .setMessage(result.message)
                        .setPositiveButton("確定", null)
                        .show()
                }
            }
        }
    }

    /**
     * 新增車輛 Dialog (Primary Key 廠牌可輸入)
     */
    private fun showAddCarDialog() {
        val dialogBinding = DialogCarBinding.inflate(layoutInflater)
        dialogBinding.tvDialogHint.text = "請輸入新車輛資訊。廠牌為鍵值 (Primary Key)，新增後不可修改。"

        MaterialAlertDialogBuilder(this)
            .setTitle("新增中古車輛")
            .setView(dialogBinding.root)
            .setPositiveButton("新增") { _, _ ->
                val brand = dialogBinding.etBrand.text.toString().trim()
                val model = dialogBinding.etModel.text.toString().trim()
                val yearStr = dialogBinding.etYear.text.toString().trim()
                val priceStr = dialogBinding.etPrice.text.toString().trim()

                val year = yearStr.toIntOrNull() ?: 0
                val price = priceStr.toLongOrNull() ?: 0L

                viewModel.insertCar(brand, model, year, price)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /**
     * 修改車輛 Dialog (Primary Key 廠牌鎖定不可修改)
     */
    private fun showEditCarDialog(car: UsedCar) {
        val dialogBinding = DialogCarBinding.inflate(layoutInflater)

        // 預填資料
        dialogBinding.etBrand.setText(car.brand)
        dialogBinding.etModel.setText(car.model)
        dialogBinding.etYear.setText(car.year.toString())
        dialogBinding.etPrice.setText(car.price.toString())

        // 鎖定 Primary Key 廠牌
        dialogBinding.etBrand.isEnabled = false
        dialogBinding.tilBrand.helperText = "廠牌為 Primary Key 主鍵，鎖定不可修改"
        dialogBinding.tvDialogHint.text = "可修改車型、年份與價格資訊。"

        MaterialAlertDialogBuilder(this)
            .setTitle("修改車輛資料 (${car.brand})")
            .setView(dialogBinding.root)
            .setPositiveButton("儲存修改") { _, _ ->
                val model = dialogBinding.etModel.text.toString().trim()
                val yearStr = dialogBinding.etYear.text.toString().trim()
                val priceStr = dialogBinding.etPrice.text.toString().trim()

                val year = yearStr.toIntOrNull() ?: 0
                val price = priceStr.toLongOrNull() ?: 0L

                viewModel.updateCar(car.brand, model, year, price)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /**
     * 刪除車輛確認 Dialog
     */
    private fun showDeleteConfirmationDialog(car: UsedCar) {
        MaterialAlertDialogBuilder(this)
            .setTitle("刪除車輛確認")
            .setMessage("確定要刪除「${car.brand} ${car.model}」的車輛資料嗎？此動作無法復原。")
            .setPositiveButton("確定刪除") { _, _ ->
                viewModel.deleteCar(car)
            }
            .setNegativeButton("取消", null)
            .show()
    }
}
