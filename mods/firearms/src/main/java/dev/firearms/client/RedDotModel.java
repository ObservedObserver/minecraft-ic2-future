package dev.firearms.client;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.rendertype.RenderTypes;
/** Open aperture: no opaque lens plane between the dot and the world. */
final class RedDotModel extends Model<Boolean> {
    RedDotModel(){super(RedDotGeometry.bake(),RenderTypes::entityCutout);}
}
