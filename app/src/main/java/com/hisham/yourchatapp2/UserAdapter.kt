package com.hisham.yourchatapp2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.DiffUtil
import com.hisham.yourchatapp2.models.User
import de.hdodenhof.circleimageview.CircleImageView

class UserAdapter(
    private var userList: List<User>,
    private val onItemClick: (User) -> Unit
) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_user, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = userList[position]
        holder.bind(user)
        holder.itemView.setOnClickListener { onItemClick(user) }
    }

    override fun getItemCount() = userList.size

    fun updateUsers(newList: List<User>) {
        val diffCallback = UserDiffCallback(userList, newList)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        userList = newList
        diffResult.dispatchUpdatesTo(this)
    }

    class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameText: TextView = itemView.findViewById(R.id.userName)
        private val emailText: TextView = itemView.findViewById(R.id.userEmail)
        private val statusText: TextView = itemView.findViewById(R.id.tvStatus)
        private val avatar: CircleImageView = itemView.findViewById(R.id.userAvatar)

        fun bind(user: User) {
            nameText.text = user.name
            emailText.text = user.email

            val status = StatusFormatter.format(user.status, user.lastSeen)
            statusText.text = status
            statusText.setTextColor(
                if (user.status == "online") 0xFF4CAF50.toInt() else 0xFF9E9E9E.toInt()
            )

            AvatarLoader.load(avatar, user.avatarUrl)
        }
    }

    private class UserDiffCallback(
        private val oldList: List<User>,
        private val newList: List<User>
    ) : DiffUtil.Callback() {
        override fun getOldListSize() = oldList.size
        override fun getNewListSize() = newList.size
        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldList[oldItemPosition].uid == newList[newItemPosition].uid
        }
        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldList[oldItemPosition] == newList[newItemPosition]
        }
    }
}