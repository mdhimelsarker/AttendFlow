package com.attendflow.app.ui.fieldwork

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendflow.app.data.repository.FieldWorkRepository
import com.attendflow.app.data.repository.UserRepository
import com.attendflow.app.databinding.ActivityAdminFieldWorkBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AdminFieldWorkActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminFieldWorkBinding
    private val fieldWorkRepository = FieldWorkRepository()
    private val userRepository = UserRepository()
    private lateinit var adapter: AdminFieldWorkAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminFieldWorkBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        setupRecyclerView()
        loadActiveWorkers()
    }

    private fun setupRecyclerView() {
        adapter = AdminFieldWorkAdapter(listOf())
        binding.recyclerViewAdmin.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewAdmin.adapter = adapter
    }

    private fun loadActiveWorkers() {
        binding.progressBar.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            val result = fieldWorkRepository.getAllActiveFieldWorkers()
            withContext(Dispatchers.Main) {
                binding.progressBar.visibility = View.GONE
                if (result.isSuccess) {
                    val workers = result.getOrNull() ?: listOf()
                    adapter.updateList(workers)
                    if (workers.isEmpty()) {
                        Toast.makeText(this@AdminFieldWorkActivity, "No active field workers at the moment", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@AdminFieldWorkActivity, result.exceptionOrNull()?.message ?: "Failed to load active workers", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
