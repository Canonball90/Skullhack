package com.canon.majik.impl.modules.impl.render;

import com.canon.majik.api.utils.client.TColor;
import com.canon.majik.impl.modules.api.Category;
import com.canon.majik.impl.modules.api.Module;
import com.canon.majik.impl.setting.settings.ColorSetting;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class FogColor extends Module {

    ColorSetting color = setting("Color", new TColor(255));

    public FogColor(String name, Category category) {
        super(name, category);
    }

    @SubscribeEvent
    public void onRender(EntityViewRenderEvent.FogColors event){
        event.setRed(color.getValue().getRed());
        event.setGreen(color.getValue().getGreen());
        event.setBlue(color.getValue().getBlue());
    }
}
