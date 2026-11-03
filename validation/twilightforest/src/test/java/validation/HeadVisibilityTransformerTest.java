package validation;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;
import twilightforest.asm.transformers.render.HideHeadUnderTrophyTransformer;
import static org.junit.jupiter.api.Assertions.*;

class HeadVisibilityTransformerTest {
	@Test void targetsActualNativePreparationAndRestoresAfterRendering() throws Exception {
		var clazz = new ClassNode();
		try (var input = ModelFeatureRenderer.class.getResourceAsStream("ModelFeatureRenderer.class")) {
			assertNotNull(input); new ClassReader(input).accept(clazz, 0);
		}
		var method = clazz.methods.stream().filter(m -> m.name.equals("prepareModel")).findFirst().orElseThrow();
		assertEquals("(Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$Submit;)V", method.desc);
		new HideHeadUnderTrophyTransformer().transform(clazz, null);
		List<String> relevantCalls = new ArrayList<>();
		for (var insn : method.instructions) {
			if (insn instanceof MethodInsnNode call && (call.name.equals("setupAnim") || call.name.equals("renderToBuffer")
				|| call.owner.equals("twilightforest/asmhooks/RenderHooks"))) relevantCalls.add(call.name);
		}
		assertEquals(List.of("setupAnim", "applyHeadVisibility", "renderToBuffer", "restoreHeadVisibility"), relevantCalls);
		new Analyzer<>(new BasicVerifier()).analyze(clazz.name, method);
	}

	@Test void followsWrappedBodyWithoutDependingOnGeneratedName() throws Exception {
		var clazz = new ClassNode();
		try (var input = ModelFeatureRenderer.class.getResourceAsStream("ModelFeatureRenderer.class")) {
			new ClassReader(input).accept(clazz, 0);
		}
		var body = clazz.methods.stream().filter(m -> m.name.equals("prepareModel")).findFirst().orElseThrow();
		body.name = "arbitraryWrappedBody";
		var wrapper = new MethodNode(body.access, "prepareModel", body.desc, null, null);
		wrapper.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
		wrapper.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
		wrapper.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, clazz.name, body.name, body.desc, false));
		wrapper.instructions.add(new InsnNode(Opcodes.RETURN));
		clazz.methods.add(wrapper);
		new HideHeadUnderTrophyTransformer().transform(clazz, null);
		var calls = new ArrayList<String>();
		for (var insn : body.instructions) {
			if (insn instanceof MethodInsnNode call && (call.name.equals("setupAnim") || call.name.equals("renderToBuffer")
				|| call.owner.equals("twilightforest/asmhooks/RenderHooks"))) calls.add(call.name);
		}
		assertEquals(List.of("setupAnim", "applyHeadVisibility", "renderToBuffer", "restoreHeadVisibility"), calls);
		new Analyzer<>(new BasicVerifier()).analyze(clazz.name, body);
	}

	@Test void followsLambdaBridgeUsedByMixinExtras() throws Exception {
		var clazz = new ClassNode();
		try (var input = ModelFeatureRenderer.class.getResourceAsStream("ModelFeatureRenderer.class")) {
			new ClassReader(input).accept(clazz, 0);
		}
		var body = clazz.methods.stream().filter(m -> m.name.equals("prepareModel")).findFirst().orElseThrow();
		body.name = "wrapped";
		var bridge = new MethodNode(Opcodes.ACC_PRIVATE, "bridge", "([Ljava/lang/Object;)Ljava/lang/Void;", null, null);
		bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, clazz.name, body.name, body.desc, false));
		clazz.methods.add(bridge);
		var wrapper = new MethodNode(body.access, "prepareModel", body.desc, null, null);
		wrapper.instructions.add(new InvokeDynamicInsnNode("call", "()Ljava/lang/Runnable;",
			new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory", "()V", false),
			new org.objectweb.asm.Handle(Opcodes.H_INVOKESPECIAL, clazz.name, bridge.name, bridge.desc, false)));
		wrapper.instructions.add(new InsnNode(Opcodes.RETURN));
		clazz.methods.add(wrapper);
		new HideHeadUnderTrophyTransformer().transform(clazz, null);
		assertEquals(1, java.util.stream.StreamSupport.stream(body.instructions.spliterator(), false)
			.filter(i -> i instanceof MethodInsnNode c && c.name.equals("applyHeadVisibility")).count());
		new Analyzer<>(new BasicVerifier()).analyze(clazz.name, body);
	}

	@Test void rejectsAmbiguousPreparationBodies() throws Exception {
		var clazz = new ClassNode();
		try (var input = ModelFeatureRenderer.class.getResourceAsStream("ModelFeatureRenderer.class")) {
			new ClassReader(input).accept(clazz, 0);
		}
		var body = clazz.methods.stream().filter(m -> m.name.equals("prepareModel")).findFirst().orElseThrow();
		var duplicate = new MethodNode(body.access, "duplicate", body.desc, null, null);
		body.accept(duplicate);
		duplicate.name = "duplicate";
		clazz.methods.add(duplicate);
		body.instructions.insert(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, clazz.name, duplicate.name, duplicate.desc, false));
		assertThrows(IllegalStateException.class, () -> new HideHeadUnderTrophyTransformer().transform(clazz, null));
	}

	@Test void incompatibleNativeTargetsFailExplicitly() {
		var clazz = new ClassNode();
		var method = new MethodNode(Opcodes.ACC_PRIVATE, "prepareModel", "(Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$Submit;)V", null, null);
		clazz.methods.add(method);
		method.instructions.add(new InsnNode(Opcodes.RETURN));
		assertThrows(IllegalStateException.class, () -> new HideHeadUnderTrophyTransformer().transform(clazz, null));
	}
}
