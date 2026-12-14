package com.jerry.pet;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import java.util.function.Consumer;

/** Scoped Android APIs only. Radio and privacy settings stay user-operated. */
final class DeviceControls {
    static boolean run(Context context,String transcript,Consumer<String> reply){
        DeviceCommand command=DeviceCommand.parse(transcript);
        switch(command.kind){
            case NONE:return false;
            case PANEL:
                reply.accept(panel(context,command.panel)?"Opened Android settings. You can make the change there.":"This phone couldn’t open that settings screen.");
                return true;
            case TORCH_ON:case TORCH_OFF:
                reply.accept(torch(context,command.kind==DeviceCommand.Kind.TORCH_ON));return true;
            default:reply.accept(media(context,command));return true;
        }
    }
    private static String media(Context c,DeviceCommand cmd){
        AudioManager audio=c.getSystemService(AudioManager.class);
        if(audio==null)return "Media volume isn’t available on this device.";
        try{
            int stream=AudioManager.STREAM_MUSIC, flags=AudioManager.FLAG_SHOW_UI;
            if(cmd.kind!=DeviceCommand.Kind.MEDIA_READ&&audio.isVolumeFixed())return "This device has fixed media volume.";
            int min=Build.VERSION.SDK_INT>=28?audio.getStreamMinVolume(stream):0;
            int max=audio.getStreamMaxVolume(stream);
            if(max<=min)return "Media volume can’t be adjusted on this device.";
            switch(cmd.kind){
                case UP:audio.adjustStreamVolume(stream,AudioManager.ADJUST_RAISE,flags);break;
                case DOWN:audio.adjustStreamVolume(stream,AudioManager.ADJUST_LOWER,flags);break;
                case MUTE:audio.adjustStreamVolume(stream,AudioManager.ADJUST_MUTE,flags);break;
                case UNMUTE:audio.adjustStreamVolume(stream,AudioManager.ADJUST_UNMUTE,flags);break;
                case MEDIA_SET:audio.setStreamVolume(stream,min+Math.round((max-min)*cmd.percent/100f),flags);break;
                default:break;
            }
            if(audio.isStreamMute(stream))return "Media volume is muted.";
            int now=Math.round(100f*(audio.getStreamVolume(stream)-min)/(max-min));
            return "Media volume is at "+Math.max(0,Math.min(100,now))+" percent.";
        }catch(RuntimeException error){return "Android couldn’t change or read that media volume.";}
    }
    private static String torch(Context c,boolean on){
        if(!c.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH))return "This phone doesn’t report a flashlight.";
        if(c.checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
            return launch(c,new Intent(c,TorchPermissionActivity.class))?
                "Allow flashlight access, then say the command again.":"Allow camera permission for Friday in Android app settings, then try again.";
        }
        CameraManager manager=c.getSystemService(CameraManager.class);
        if(manager==null)return "The flashlight isn’t available.";
        try{
            String chosen=null;
            for(String id:manager.getCameraIdList()){
                CameraCharacteristics properties=manager.getCameraCharacteristics(id);
                if(!Boolean.TRUE.equals(properties.get(CameraCharacteristics.FLASH_INFO_AVAILABLE)))continue;
                if(chosen==null)chosen=id;
                if(Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK).equals(properties.get(CameraCharacteristics.LENS_FACING))){chosen=id;break;}
            }
            if(chosen==null)return "This phone doesn’t report a usable flashlight.";
            manager.setTorchMode(chosen,on);
            return on?"Flashlight on.":"Flashlight off.";
        }catch(CameraAccessException|RuntimeException e){return "The flashlight is unavailable right now. Check whether another app is using the camera.";}
    }
    private static boolean panel(Context c,DeviceCommand.Panel panel){
        String modern=null,fallback;
        switch(panel){
            case INTERNET:modern=Settings.Panel.ACTION_INTERNET_CONNECTIVITY;fallback=Settings.ACTION_WIRELESS_SETTINGS;break;
            case WIFI:modern=Settings.Panel.ACTION_WIFI;fallback=Settings.ACTION_WIFI_SETTINGS;break;
            case BLUETOOTH:fallback=Settings.ACTION_BLUETOOTH_SETTINGS;break;
            case NFC:modern=Settings.Panel.ACTION_NFC;fallback=Settings.ACTION_NFC_SETTINGS;break;
            case AIRPLANE:fallback=Settings.ACTION_AIRPLANE_MODE_SETTINGS;break;
            case DND:fallback="android.settings.ZEN_MODE_SETTINGS";break;
            case DISPLAY:fallback=Settings.ACTION_DISPLAY_SETTINGS;break;
            case BATTERY:fallback=Settings.ACTION_BATTERY_SAVER_SETTINGS;break;
            case NOTIFICATIONS:fallback="android.settings.NOTIFICATION_SETTINGS";break;
            case LOCATION:fallback=Settings.ACTION_LOCATION_SOURCE_SETTINGS;break;
            case VOLUME:modern=Settings.Panel.ACTION_VOLUME;fallback=Settings.ACTION_SOUND_SETTINGS;break;
            case APP:return launch(c,new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",c.getPackageName(),null)));
            default:return false;
        }
        return (modern!=null&&Build.VERSION.SDK_INT>=29&&launch(c,new Intent(modern)))||launch(c,new Intent(fallback));
    }
    private static boolean launch(Context c,Intent intent){
        try{c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return true;}
        catch(ActivityNotFoundException|SecurityException e){return false;}
    }
    private DeviceControls(){}
}
