package com.example.safe_zone.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.safe_zone.model.TransitMode;

import com.google.android.gms.location.ActivityTransitionEvent;
import com.google.android.gms.location.ActivityTransitionResult;
import com.google.android.gms.location.DetectedActivity;

public class ActivityTransitionReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ActivityTransitionResult.hasResult(intent)) {
            ActivityTransitionResult result = ActivityTransitionResult.extractResult(intent);
            if (result != null) {
                for (ActivityTransitionEvent event : result.getTransitionEvents()) {
                    String activityName = getActivityName(event.getActivityType());
                    boolean isEnter = event.getTransitionType() == com.google.android.gms.location.ActivityTransition.ACTIVITY_TRANSITION_ENTER;
                    
                    if (isEnter) {
                        TransitMode mode = TransitMode.fromString(activityName);
                        TrackingManager.getInstance(context).onActivityChanged(mode);
                    }
                }
            }
        }
    }

    private String getActivityName(int activityType) {
        switch (activityType) {
            case DetectedActivity.WALKING: return "walking";
            case DetectedActivity.RUNNING: return "running";
            case DetectedActivity.IN_VEHICLE: return "in_vehicle";
            case DetectedActivity.ON_BICYCLE: return "on_bicycle";
            case DetectedActivity.STILL: return "still";
            default: return "unknown";
        }
    }
}
