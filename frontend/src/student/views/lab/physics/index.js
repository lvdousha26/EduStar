/**
 * algorithm-animation — 2D 物理沙盒 SDK
 *
 * @example
 * import { Engine, GameObject, RigidBody, Vector2 } from './physics/index.js'
 * const engine = new Engine({ canvas })
 * const ball = engine.createGameObject('ball', { position: new Vector2(100, 0) })
 * ball.addComponent(new RigidBody({ mass: 5, gravity: true }))
 * engine.start()
 */

// 核心
export { Engine } from './Engine.js'
export { GameObject } from './object/GameObject.js'
export { Component } from './object/Component.js'
export { Constraint } from './physics/Constraint.js'
export { ComponentExecutor } from './mechanism/ComponentExecutor.js'
export { UpdateStage } from './mechanism/UpdateStage.js'

// 数学
export { Vector2 } from './util/Vector2.js'
export { invSqrt, sqrt } from './util/MathUtil.js'

// 内置组件
export { Transform, PositionSetStrategy } from './object/component/Transform.js'
export { RigidBody } from './component/rigidbody/RigidBody.js'
export { RoundCollider } from './component/collider/RoundCollider.js'
export { DistanceConstraint } from './component/constraint/DistanceConstraint.js'
export { SpringConstraint } from './component/constraint/SpringConstraint.js'
export { SoftAngleConstraint } from './component/constraint/SoftAngleConstraint.js'
export { PolarSpringConstraint } from './component/constraint/PolarSpringConstraint.js'
export { animSlingTo, attachPolarLink, isAtPolarSlot, isAtHeapDescentSlot, isAtDescentStepProgress, polarAngleDeg, angleDiffDeg, animOneWaySlingTo, animOneWaySlingToChild, animOneWaySlingToPoint } from './function/polarLink.js'
export { ArrayList, ArrayListOrientation, createList, animSlingToPoint, attachZeroSpring, isAtPoint } from '../prefabs/arrayList.js'
export { LinkedList, LinkedListOrientation, createLinkedList } from '../prefabs/linkedList.js'
export { Array2D, createArray2D } from '../prefabs/array2d.js'
export {
  Heap,
  createHeap,
  heapSlotPosition,
  heapIndexDepth,
  heapParentIndex,
  heapChildIndex,
  createHeapSlot,
} from '../prefabs/heap.js'
export {BstTree, createBstTree} from '../prefabs/bst.js'
export { Node, createNode, DEFAULT_NODE_COLOR, hslForValue, heapChildSlotPosition, heapAngle } from '../prefabs/node.js'
export { Link, createLink } from '../prefabs/link.js'
export { Pointer, createPointer } from '../prefabs/pointer.js'
export { RepulsionForce } from './component/force/RepulsionForce.js'
export { DragForce } from './component/force/DragForce.js'
export { MouseDrag } from './component/control/MouseDrag.js'
export { Trigger } from './component/trigger/Trigger.js'
export { NodeValue } from './component/data/NodeValue.js'
export { Render } from './component/render/Render.js'
export { NodeRender } from './component/render/NodeRender.js'
export { ArrayListRender } from './component/render/ArrayListRender.js'
export { LinkedListRender } from './component/render/LinkedListRender.js'
export { Array2DRender } from './component/render/Array2DRender.js'
export { LinkRender } from './component/render/LinkRender.js'
export { PointerRender } from './component/render/PointerRender.js'
export { hermiteToBezier, hermiteTangentLength, hermiteTangents, strokeHermite, unitDirectionScreenDeg, jumpSkipTangentDirs } from './util/hermite.js'
export { renderFrame } from '../render/RenderPipeline.js'
