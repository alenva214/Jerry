package com.jerry.pet;
import static com.jerry.pet.DeviceCommand.Kind.*;
public final class DeviceCommandTest {
    private static void expect(String text,DeviceCommand.Kind kind){
        if(DeviceCommand.parse(text).kind!=kind)throw new AssertionError(text+": "+DeviceCommand.parse(text).kind);
    }
    public static void main(String[] args){
        expect("Volume up!",UP);expect("Turn down the volume",DOWN);expect("Mute media",MUTE);expect("Unmute media",UNMUTE);
        expect("What’s the media volume?",MEDIA_READ);
        expect("Please, turn on the flashlight.",TORCH_ON);expect("torch off",TORCH_OFF);
        for(String s:new String[]{"Open wi-fi settings","Open bluetooth settings","Open display settings","Open battery saver settings","Open notification settings","Open Jerry permissions","Open volume settings"})expect(s,PANEL);
        for(String s:new String[]{"I want to open wifi settings","Turn off wifi","Mute calls","Change system volume","Set media volume to 101 percent","Set media volume to five hundred","Turn flashlight on then open files","Torch on\nTorch off","Set media volume to -20 percent"})expect(s,NONE);
        for(String s:new String[]{"Set media volume to fifty-five percent","Set the volume to 55%","Set media volume to 55"}){
            DeviceCommand cmd=DeviceCommand.parse(s);
            if(cmd.kind!=MEDIA_SET||cmd.percent!=55)throw new AssertionError(s);
        }
        System.out.println("Device commands: bounded media volume, Android panels, and anchored torch phrases passed");
    }
}
