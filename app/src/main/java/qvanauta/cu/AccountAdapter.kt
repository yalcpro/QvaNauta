package qvanauta.cu

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import qvanauta.cu.data.Account

class AccountAdapter(
    private val onClick: (Account) -> Unit,
    private val onLongClick: (Account) -> Unit
) : RecyclerView.Adapter<AccountAdapter.VH>() {

    private var items: List<Account> = emptyList()

    @Suppress("NotifyDataSetChanged")
    fun submit(list: List<Account>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val alias: TextView = v.findViewById(R.id.item_alias)
        val user: TextView = v.findViewById(R.id.item_user)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_account, parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val a = items[position]
        holder.alias.text = a.alias
        holder.user.text = a.username
        holder.itemView.setOnClickListener { onClick(a) }
        holder.itemView.setOnLongClickListener { onLongClick(a); true }
    }

    override fun getItemCount() = items.size
}
