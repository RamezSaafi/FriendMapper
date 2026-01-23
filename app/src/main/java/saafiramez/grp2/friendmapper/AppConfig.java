package saafiramez.grp2.friendmapper;

public class AppConfig {

    // --- SINGLE POINT OF CHANGE ---
    // Update this IP address when your Wi-Fi network changes.
    // Or, replace it with your Ngrok URL.
    private static final String IP_ADDRESS = "192.168.1.24"; // Example: "random-string.ngrok-free.app"

    // --- API ENDPOINTS ---
    // We build the full URLs here so we never have to type them again.
    private static final String BASE_URL = "http://" + IP_ADDRESS + "/friend-mapper/";

    public static final String URL_LOGIN = BASE_URL + "login.php";
    public static final String URL_REGISTER = BASE_URL + "register.php";
    public static final String URL_SEARCH_USERS = BASE_URL + "search_users.php";
    public static final String URL_FRIEND_REQUEST = BASE_URL + "friend_request.php";
    public static final String URL_GET_FRIENDS_LIST = BASE_URL + "get_friends_list.php";
    public static final String URL_UPDATE_LOCATION = BASE_URL + "update_location.php";
    public static final String URL_GET_FRIEND_NAME = BASE_URL + "get_friend_name.php";
    public static final String URL_CLEAR_LOCATIONS = BASE_URL + "clear_all_locations.php";

}