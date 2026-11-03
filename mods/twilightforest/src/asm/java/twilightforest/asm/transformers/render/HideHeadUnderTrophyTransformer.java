package twilightforest.asm.transformers.render;

import net.neoforged.neoforgespi.transformation.ProcessorName;
import net.neoforged.neoforgespi.transformation.SimpleClassProcessor;
import net.neoforged.neoforgespi.transformation.SimpleTransformationContext;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Handle;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import twilightforest.asm.ASMUtil;

import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;

/**
 * {@link twilightforest.asmhooks.RenderHooks#applyHeadVisibility}
 */
public class HideHeadUnderTrophyTransformer extends SimpleClassProcessor {

	@Override
	public ProcessorName name() {
		return ASMUtil.named("hide_head_under_trophy");
	}

	private static final String PREPARE_DESC = "(Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$Submit;)V";

	@Override
	public void transform(ClassNode clazz, SimpleTransformationContext context) {
		var entry = clazz.methods.stream().filter(m -> m.name.equals("prepareModel") && m.desc.equals(PREPARE_DESC))
			.findFirst().orElseThrow(() -> new IllegalStateException("Missing native model prepare target"));
		// MixinExtras WrapMethod moves the original body into a helper. Follow actual
		// calls rather than depending on Iris's generated method name.
		var candidates = new ArrayList<MethodNode>();
		findPreparationBody(clazz, entry, new HashSet<>(), candidates);
		if (candidates.size() != 1) throw new IllegalStateException("Expected one native model setupAnim body, found " + candidates.size());
		transformBody(candidates.getFirst());
	}

	private static void findPreparationBody(ClassNode clazz, MethodNode method, Set<MethodNode> visited, List<MethodNode> candidates) {
		if (!visited.add(method)) return;
		if (method.desc.equals(PREPARE_DESC) && (method.access & Opcodes.ACC_STATIC) == 0 && ASMUtil.findMethodInstructions(method, Opcodes.INVOKEVIRTUAL, "net/minecraft/client/model/Model", "setupAnim", "(Ljava/lang/Object;)V").count() == 1) {
			candidates.add(method);
		}
		for (var insn : method.instructions) {
			if (insn instanceof MethodInsnNode call && call.owner.equals(clazz.name)) {
				clazz.methods.stream().filter(m -> m.name.equals(call.name) && m.desc.equals(call.desc))
					.forEach(m -> findPreparationBody(clazz, m, visited, candidates));
			}
			if (insn instanceof InvokeDynamicInsnNode dynamic) {
				for (var argument : dynamic.bsmArgs) {
					if (argument instanceof Handle handle && handle.getOwner().equals(clazz.name)) {
						clazz.methods.stream().filter(m -> m.name.equals(handle.getName()) && m.desc.equals(handle.getDesc()))
							.forEach(m -> findPreparationBody(clazz, m, visited, candidates));
					}
				}
			}
		}
	}

	private static void transformBody(MethodNode node) {
		ASMUtil.findMethodInstructions(
			node,
			Opcodes.INVOKEVIRTUAL,
			"net/minecraft/client/model/Model",
			"setupAnim",
			"(Ljava/lang/Object;)V"
		).findFirst().map(target -> {
			node.instructions.insert(target, ASMUtil.listOf(
				new VarInsnNode(Opcodes.ALOAD, 1),
				new MethodInsnNode(Opcodes.INVOKESTATIC,
					"twilightforest/asmhooks/RenderHooks",
					"applyHeadVisibility",
					"(Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$Submit;)V",
					false)
			));
			return target;
		}).orElseThrow(() -> new IllegalStateException("Missing native model setupAnim target"));

		var returns = ASMUtil.findInstructions(node, Opcodes.RETURN).toList();
		if (returns.isEmpty()) throw new IllegalStateException("Missing model prepare return");
		for (var target : returns) {
			node.instructions.insertBefore(target, ASMUtil.listOf(
				new VarInsnNode(Opcodes.ALOAD, 1),
				new MethodInsnNode(Opcodes.INVOKESTATIC,
					"twilightforest/asmhooks/RenderHooks",
					"restoreHeadVisibility",
					"(Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$Submit;)V",
					false)
			));
		}
	}

	@Override
	public Set<SimpleClassProcessor.Target> targets() {
		return Set.of(new SimpleClassProcessor.Target("net.minecraft.client.renderer.feature.ModelFeatureRenderer"));
	}

}
