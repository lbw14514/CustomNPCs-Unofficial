package noppes.npcs.api.wrapper.data;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import noppes.npcs.api.entity.data.IAttributeModifier;
import noppes.npcs.api.entity.data.INpcAttribute;

public class AttributeModifierWrapper implements IAttributeModifier {

    private final INpcAttribute parent;
    private final AttributeModifier modifer;

    public AttributeModifierWrapper(INpcAttribute attribute, AttributeModifier modiferIn) {
        modifer = modiferIn;
        parent = attribute;
    }

    @Override
    public double getAmount() { return modifer.amount(); }

    @Override
    public String getId() { return modifer.id().toString(); }

    @Override
    public AttributeModifier getMCModifier() { return modifer; }

    @Override
    public String getName() { return modifer.id().toString(); }

    @Override
    public int getOperation() { return modifer.operation().ordinal(); }

    @Override
    public IAttributeModifier setAmount(double amount) {
        AttributeModifier newModifier = new AttributeModifier(modifer.id(), amount, modifer.operation());
        if (parent != null) {
            parent.getMCAttribute().removeModifier(modifer);
            parent.getMCAttribute().addTransientModifier(newModifier);
            return parent.getModifier(newModifier.id().toString());
        }
        return new AttributeModifierWrapper(null, newModifier);
    }

    @Override
    public IAttributeModifier setName(String name) {
        Identifier id = AttributeHelper.toModifierId(name);
        AttributeModifier newModifier = new AttributeModifier(id, modifer.amount(), modifer.operation());
        if (parent != null) {
            parent.getMCAttribute().removeModifier(modifer);
            parent.getMCAttribute().addTransientModifier(newModifier);
            return parent.getModifier(newModifier.id().toString());
        }
        return new AttributeModifierWrapper(null, newModifier);
    }

    @Override
    public void setOperation(int operation) {
        AttributeModifier newModifier = new AttributeModifier(modifer.id(), modifer.amount(), AttributeModifier.Operation.values()[operation % AttributeModifier.Operation.values().length]);
        if (parent != null) {
            parent.getMCAttribute().removeModifier(modifer);
            parent.getMCAttribute().addTransientModifier(newModifier);
        }
    }

    @Override
    public String toString() {
        return modifer.toString().replace("AttributeModifier", "AttributeModifierWrapper");
    }
}