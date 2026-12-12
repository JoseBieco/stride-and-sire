package com.josebieco.strideandsire.client;

import com.josebieco.strideandsire.StrideAndSire;
import com.josebieco.strideandsire.render.SaddlebagRendering;
import java.util.Set;
import net.minecraft.client.model.animal.equine.AbstractEquineModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.DonkeyRenderState;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.resources.Identifier;

/**
 * Two leather side bags hanging on the flanks just behind the saddle, joined by a strap across the back, with a rolled
 * bedroll tied on behind the saddle. Designed in Blockbench (Modded Entity, per-face UVs matching the boxes below).
 *
 * <p>Built like vanilla's {@code EquineSaddleModel}: the adult equine part tree ({@link AbstractEquineModel#createBodyMesh})
 * with every vanilla cube stripped, so {@link AbstractEquineModel#setupAnim} poses the {@code body} part exactly like the
 * horse's own body (rearing tilt included) and the bags, children of {@code body}, follow it. The per-type mesh scale
 * (horse 1.1, donkey 0.87, mule 0.92, undead horses 1.0) lives on the root part's pose; {@link SaddlebagLayer} copies
 * the parent model's root pose onto this model's root, so a single layer definition serves every equine renderer.
 *
 * <p>Geometry in body-local model pixels (body box x -5..5, y -8..2, z -17..5; saddle box x ±5.5, y -8.5..1.5,
 * z -9.5..0.5; donkey/mule chests x ±5..±8, y -8..0, z -4..4). Boxes use integer nominal sizes (so the box unwrap lands
 * on whole texels) and a per-axis {@link CubeDeformation} for the real size. Per side (left shown, the right mirrors x):
 * <ul>
 *   <li>bag x 5.1..7.1, y -6..-1, z 0..6 (front edge tucked under the saddle's back edge);</li>
 *   <li>flap fold on top x 5.1..7.1, y -6.5..-6, and flap over the outer face x 7.1..7.6, y -6.5..-3.25, both
 *       z -0.25..6.25;</li>
 *   <li>buckle tongue x 7.6..7.85, y -4.5..-2.25, z 2.5..3.5, buckle x 7.85..8.1, y -4.25..-3.25, z 2.25..3.75;</li>
 *   <li>back pocket x 5.6..6.6, y -4.5..-1.5, z 6..6.75;</li>
 *   <li>hanging strap x 5.05..5.35, z 2.5..3.5, from y -8.2 down into the bag (y -5.5).</li>
 * </ul>
 * Shared ({@value #BEDROLL} part): back strap x ±5.25, y -8.3..-7.95, z 2.55..3.45; bedroll x ±4.5, y -10..-7.95,
 * z 0.75..2.5; two ties x ±2.5..±3.25, y -10.2..-7.9, z 0.6..2.65. Their bottoms sink into the body so no bottom face
 * shares the body's top plane.
 *
 * <p>On a chested Donkey/Mule ({@link DonkeyRenderState#hasChest}, rule {@link SaddlebagRendering#placementFor}) the bags
 * would sit inside the chest box, so {@link #setupAnim} swaps to an identical pair dropped by {@value #UNDER_CHEST_DROP}
 * px (flap top at y 0.05, entirely below the chest's bottom face y 0), hanging against the belly/upper hind legs, with a
 * longer hanging strap that runs from the back strap down through the chest. No bag face is coplanar with a body,
 * saddle or chest face. The right bag uses {@code mirror()} so both sides sample the same texels.
 *
 * <p>UV layout (texture {@value SaddlebagRendering#MODEL_TEXTURE_WIDTH}x{@value SaddlebagRendering#MODEL_TEXTURE_HEIGHT},
 * standard box unwrap): see the {@code texOffs} below; {@code tools/pixelart/generate.py} ({@code BAG_MODEL_BOXES})
 * paints that layout and must change with it.
 */
public class SaddlebagModel extends AbstractEquineModel<EquineRenderState> {
    public static final ModelLayerLocation LAYER =
        new ModelLayerLocation(Identifier.fromNamespaceAndPath(StrideAndSire.MODID, "saddlebag"), "main");

    static final String LEFT_BAG = "left_saddlebag";
    static final String RIGHT_BAG = "right_saddlebag";
    static final String LEFT_BAG_UNDER_CHEST = "left_saddlebag_under_chest";
    static final String RIGHT_BAG_UNDER_CHEST = "right_saddlebag_under_chest";
    static final String BEDROLL = "bedroll";

    /** Vertical drop of the {@link SaddlebagRendering.Placement#UNDER_CHEST} variant: flap top from y -6.5 to y 0.05. */
    private static final float UNDER_CHEST_DROP = 6.55F;

    /** Bedroll ties: x 2.5..3.25, y -10.2..-7.9, z 0.6..2.65 from a 1 x 2 x 2 box. */
    private static final CubeDeformation TIE = new CubeDeformation(-0.125F, 0.15F, 0.025F);

    private final ModelPart[] flankBags;
    private final ModelPart[] underChestBags;

    public SaddlebagModel(ModelPart root) {
        super(root);
        this.flankBags = new ModelPart[] {this.body.getChild(LEFT_BAG), this.body.getChild(RIGHT_BAG)};
        this.underChestBags = new ModelPart[] {this.body.getChild(LEFT_BAG_UNDER_CHEST), this.body.getChild(RIGHT_BAG_UNDER_CHEST)};
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = createBodyMesh(CubeDeformation.NONE);
        PartDefinition root = mesh.getRoot();
        // Keep the part tree and poses (setupAnim needs body, head_parts, legs and tail) but draw none of the horse.
        root.retainExactParts(Set.of());
        PartDefinition body = root.getChild("body");
        body.addOrReplaceChild(LEFT_BAG, bag(false, false), PartPose.ZERO);
        body.addOrReplaceChild(RIGHT_BAG, bag(true, false), PartPose.ZERO);
        // Same boxes (same UVs), dropped below the chest's bottom face (y 0) instead of inside it.
        body.addOrReplaceChild(LEFT_BAG_UNDER_CHEST, bag(false, true), PartPose.offset(0.0F, UNDER_CHEST_DROP, 0.0F));
        body.addOrReplaceChild(RIGHT_BAG_UNDER_CHEST, bag(true, true), PartPose.offset(0.0F, UNDER_CHEST_DROP, 0.0F));
        body.addOrReplaceChild(BEDROLL, CubeListBuilder.create()
            .texOffs(0, 11).addBox(-5.0F, -8.625F, 2.5F, 10.0F, 1.0F, 1.0F, new CubeDeformation(0.25F, -0.325F, -0.05F))
            .texOffs(0, 13).addBox(-4.5F, -9.975F, 0.625F, 9.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, 0.025F, -0.125F))
            .texOffs(22, 11).addBox(2.375F, -10.05F, 0.625F, 1.0F, 2.0F, 2.0F, TIE)
            .texOffs(22, 11).mirror().addBox(-3.375F, -10.05F, 0.625F, 1.0F, 2.0F, 2.0F, TIE), PartPose.ZERO);
        return LayerDefinition.create(mesh, SaddlebagRendering.MODEL_TEXTURE_WIDTH, SaddlebagRendering.MODEL_TEXTURE_HEIGHT);
    }

    /**
     * One bag in flank position (left side coordinates); {@code right} mirrors it to the -x side. {@code underChest}
     * swaps the hanging strap for one long enough to reach the back strap from the dropped position.
     */
    private static CubeListBuilder bag(boolean right, boolean underChest) {
        CubeListBuilder b = CubeListBuilder.create().mirror(right);
        box(b, right, 0, 0, 5.1F, -6.0F, 0.0F, 2, 5, 6, CubeDeformation.NONE);
        box(b, right, 16, 0, 5.1F, -6.75F, 0.0F, 2, 1, 6, new CubeDeformation(0.0F, -0.25F, 0.25F));
        box(b, right, 32, 0, 6.85F, -6.375F, 0.0F, 1, 3, 6, new CubeDeformation(-0.25F, 0.125F, 0.25F));
        box(b, right, 28, 11, 7.225F, -4.375F, 2.5F, 1, 2, 1, new CubeDeformation(-0.375F, 0.125F, 0.0F));
        box(b, right, 32, 11, 7.475F, -4.25F, 2.0F, 1, 1, 2, new CubeDeformation(-0.375F, 0.0F, -0.25F));
        box(b, right, 38, 11, 5.6F, -4.5F, 5.875F, 1, 3, 1, new CubeDeformation(0.0F, 0.0F, -0.125F));
        if (underChest) {
            // y -14.75..-5.5 here = body y -8.2..1.05 once dropped.
            box(b, right, 50, 0, 4.7F, -14.625F, 2.5F, 1, 9, 1, new CubeDeformation(-0.35F, 0.125F, 0.0F));
        } else {
            box(b, right, 46, 0, 4.7F, -8.35F, 2.5F, 1, 3, 1, new CubeDeformation(-0.35F, -0.15F, 0.0F));
        }
        return b;
    }

    /** Adds a box given in left-side coordinates, reflected across x = 0 for the right bag. */
    private static void box(CubeListBuilder b, boolean right, int u, int v, float x, float y, float z, int w, int h, int d,
                            CubeDeformation deformation) {
        b.texOffs(u, v).addBox(right ? -x - w : x, y, z, w, h, d, deformation);
    }

    @Override
    public void setupAnim(EquineRenderState state) {
        super.setupAnim(state);
        boolean hasChest = state instanceof DonkeyRenderState donkey && donkey.hasChest;
        boolean underChest = SaddlebagRendering.placementFor(hasChest) == SaddlebagRendering.Placement.UNDER_CHEST;
        for (ModelPart part : this.flankBags) {
            part.visible = !underChest;
        }
        for (ModelPart part : this.underChestBags) {
            part.visible = underChest;
        }
    }
}
