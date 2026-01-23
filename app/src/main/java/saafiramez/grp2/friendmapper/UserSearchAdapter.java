package saafiramez.grp2.friendmapper;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONObject;
import java.util.List;

public class UserSearchAdapter extends RecyclerView.Adapter<UserSearchAdapter.UserViewHolder> {

    private List<JSONObject> userList;
    private OnAddFriendClickListener listener;

    public interface OnAddFriendClickListener {
        void onAddFriendClick(int friendId);
    }

    public UserSearchAdapter(List<JSONObject> userList, OnAddFriendClickListener listener) {
        this.userList = userList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.list_item_user_search, parent, false);
        return new UserViewHolder(itemView);
    }


    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        try {
            JSONObject user = userList.get(position);
            holder.usernameTextView.setText(user.getString("username"));
            holder.phoneTextView.setText(user.getString("phone_number"));

            // Get the new status field from our JSON
            String friendshipStatus = user.getString("friendship_status");

            // Use a switch statement to handle the button's state
            switch (friendshipStatus) {
                case "friends":
                    holder.sendRequestButton.setText("Friends");
                    holder.sendRequestButton.setEnabled(false);
                    break;

                case "sent":
                    holder.sendRequestButton.setText("Sent");
                    holder.sendRequestButton.setEnabled(false);
                    break;

                case "pending_approval":
                    holder.sendRequestButton.setText("Pending");
                    holder.sendRequestButton.setEnabled(false);
                    break;

                case "none":
                default:
                    holder.sendRequestButton.setText("Add");
                    holder.sendRequestButton.setEnabled(true);
                    // The click listener is only relevant for the "Add" state
                    holder.sendRequestButton.setOnClickListener(v -> {
                        try {
                            listener.onAddFriendClick(user.getInt("id"));
                            // Visually confirm the request was sent immediately
                            holder.sendRequestButton.setEnabled(false);
                            holder.sendRequestButton.setText("Sent");
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    });
                    break;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView usernameTextView, phoneTextView;
        Button sendRequestButton;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            usernameTextView = itemView.findViewById(R.id.text_view_username);
            phoneTextView = itemView.findViewById(R.id.text_view_phone);
            sendRequestButton = itemView.findViewById(R.id.button_send_request);
        }
    }
}