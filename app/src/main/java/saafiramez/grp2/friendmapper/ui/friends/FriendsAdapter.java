package saafiramez.grp2.friendmapper.ui.friends;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONObject;

import java.util.List;

import saafiramez.grp2.friendmapper.R;

public class FriendsAdapter extends RecyclerView.Adapter<FriendsAdapter.FriendViewHolder> {

    private List<JSONObject> itemList;
    private OnFriendInteractionListener listener;
    private boolean isRequestList; // Differentiates between friends and requests

    public interface OnFriendInteractionListener {
        void onRequestLocationClick(String phoneNumber);

        void onAcceptRequestClick(int friendId);

        void onDeclineRequestClick(int friendId);
    }

    public FriendsAdapter(List<JSONObject> itemList, boolean isRequestList, OnFriendInteractionListener listener) {
        this.itemList = itemList;
        this.isRequestList = isRequestList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FriendViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_friend, parent, false);
        return new FriendViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull FriendViewHolder holder, int position) {
        try {
            JSONObject item = itemList.get(position);
            int friendId = item.getInt("id");
            String username = item.getString("username");
            String phone = item.getString("phone_number");

            holder.nameTextView.setText(username);
            holder.phoneTextView.setText(phone);

            if (isRequestList) {
                // This is a friend request, show Accept/Decline
                holder.requestActionsLayout.setVisibility(View.VISIBLE);
                holder.requestLocationButton.setVisibility(View.GONE);

                holder.acceptButton.setOnClickListener(v -> listener.onAcceptRequestClick(friendId));
                holder.declineButton.setOnClickListener(v -> listener.onDeclineRequestClick(friendId));
            } else {
                // This is an accepted friend, show Request Location
                holder.requestActionsLayout.setVisibility(View.GONE);
                holder.requestLocationButton.setVisibility(View.VISIBLE);

                holder.requestLocationButton.setOnClickListener(v -> listener.onRequestLocationClick(phone));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }

    static class FriendViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView, phoneTextView;
        Button requestLocationButton, acceptButton, declineButton;
        LinearLayout requestActionsLayout;

        public FriendViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.text_view_name);
            phoneTextView = itemView.findViewById(R.id.text_view_phone);
            requestLocationButton = itemView.findViewById(R.id.button_request_location);
            acceptButton = itemView.findViewById(R.id.button_accept);
            declineButton = itemView.findViewById(R.id.button_decline);
            requestActionsLayout = itemView.findViewById(R.id.layout_request_actions);
        }
    }
}