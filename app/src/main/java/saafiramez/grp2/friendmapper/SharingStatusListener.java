// Create this new interface file in your main package
package saafiramez.grp2.friendmapper;

public interface SharingStatusListener {
    // isSharing: true if service is running, false if stopped
    // timeLeftMillis: remaining time in milliseconds
    void onSharingStatusChanged(boolean isSharing, long timeLeftMillis);
}