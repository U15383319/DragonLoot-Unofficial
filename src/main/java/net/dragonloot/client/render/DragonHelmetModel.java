package net.dragonloot.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

public final class DragonHelmetModel extends HumanoidModel<HumanoidRenderState> {
    public DragonHelmetModel() {
        super(bakeModel());
    }

    private static ModelPart bakeModel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition helmetPivot = head.addOrReplaceChild(
                "helmet_pivot",
                CubeListBuilder.create(),
                PartPose.offset(0.0F, -28.0F, 0.0F).withScale(1.19F));
        PartDefinition helmet = helmetPivot.addOrReplaceChild("helmet", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.1F))
                .texOffs(0, 16).addBox(-3.0F, -7.0F, -7.0F, 6.0F, 4.0F, 3.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        helmet.addOrReplaceChild("left_lower_horn", CubeListBuilder.create()
                .texOffs(34, 0).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(-3.0F, -5.0F, 3.0F, 0.0F, -0.3927F, 0.0F));
        helmet.addOrReplaceChild("right_lower_horn", CubeListBuilder.create()
                .texOffs(34, 0).addBox(-2.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(4.0F, -5.0F, 3.0F, 0.0F, 0.3927F, 0.0F));
        helmet.addOrReplaceChild("upper_horns", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 2.0F, 6.0F)
                .texOffs(24, 0).addBox(4.8F, 0.0F, 0.0F, 2.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(-2.9F, -8.0F, 2.0F, 0.7854F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }
}
