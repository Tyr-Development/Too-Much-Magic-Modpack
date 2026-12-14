import net.minecraft.world.food.FoodConstants;

/** Installed vanilla constant calculation; no Minecraft boot, mods or live player. */
public final class NativeFoodRemainderProbe {
    public static void main(String[] args) {
        float carrot = FoodConstants.saturationByModifier(6, 1.2f);
        float apple = FoodConstants.saturationByModifier(4, 1.2f);
        float saturation = carrot;
        for (int i=0;i<14;i++) saturation=Math.max(saturation-1.0f,0.0f);
        float beforeApple=saturation;
        saturation=Math.min(saturation+apple,20.0f);
        float afterApple=saturation;
        for (int i=0;i<10;i++) saturation=Math.max(saturation-1.0f,0.0f);
        if (Float.floatToRawIntBits(saturation)!=Float.floatToRawIntBits(0x1p-20f))
            throw new AssertionError("did not reproduce live residue");
        System.out.println("golden_carrot="+Double.toString(carrot));
        System.out.println("after14ordinaryDebits="+Double.toString(beforeApple));
        System.out.println("golden_apple="+Double.toString(apple));
        System.out.println("afterApple="+Double.toString(afterApple));
        System.out.println("after10ordinaryDebits="+Double.toString(saturation));
        System.out.println("PASS: exact live remainder from installed vanilla FoodConstants and FoodData-equivalent float add/clamp/debit; no first-party classes loaded.");
        System.out.println("LIMITATION: possible consumption/depletion sequence, not timestamped reconstruction of player history or live mixin replay.");
    }
}
