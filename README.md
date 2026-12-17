# FriendMapper

Android app to share your location with friends for a limited time. The request travels by SMS, and nothing is shared until the other person accepts.

## How it works

1. You search for a person and add them as a friend.
2. You ask for their location. They get an SMS, and the app shows a request to accept or decline.
3. If they accept, their phone sends its position every 10 to 15 seconds, and you see it on the map.
4. Sharing stops by itself after one hour, or earlier if they stop it.

## Built with

Java · Android SDK (Android 7 and later) · Google Maps · Fused Location Provider · Volley

## Worth a look

- `LocationSharingService.java`: a foreground service that sends the position, with a one-hour limit
- `SmsReceiver.java`: reads the request and reply messages

## Run it

Open the folder in Android Studio, put your own Google Maps key in `AndroidManifest.xml`, and set your server address in `AppConfig.java` and `SmsReceiver.java`.

The app talks to a small PHP API for accounts, friends and positions, which is not part of this repository.
