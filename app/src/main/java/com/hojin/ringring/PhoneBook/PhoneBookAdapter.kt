package com.hojin.ringring.PhoneBook

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.hojin.ringring.databinding.ItemPhonebooklistBinding
import com.hojin.ringring.model.Phone
import com.hojin.ringring.util.DBHelper

class PhoneBookAdapter(private val context: Context) : RecyclerView.Adapter<PhoneBookAdapter.Holder>() {
    var listData = ArrayList<Phone>()
    private val dbHelper = DBHelper(context)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemPhonebooklistBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun getItemCount(): Int = listData.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val phone = listData[position]
        holder.bind(phone, position)
    }

    inner class Holder(private val binding: ItemPhonebooklistBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(phone: Phone, position: Int) {
            binding.phoneDbnum.text = (position + 1).toString()
            binding.phoneName.text = phone.getName()
            binding.phoneNumber.text = phone.getNumber()
            
            // 기존 리스너 제거 후 설정 (재활용 이슈 방지)
            binding.phoneSwitch.setOnCheckedChangeListener(null)
            binding.phoneSwitch.isChecked = phone.getUsing() == "true"
            
            binding.phoneSwitch.setOnCheckedChangeListener { _, isChecked ->
                val status = if (isChecked) "true" else "false"
                phone.setUsing(status)
                dbHelper.updateUsingPhoneItem(phone)
            }
        }
    }
}
