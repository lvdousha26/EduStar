/** 排序场景共用的弹簧参数：略提高刚度，让节点到位更快 */
export const SORT_ANIM_OPTS = {
  slingStiffness: 520,
  linkStiffness: 400,
  damping: 10,
  softZone: 5,
  maxForce: 18000,
}

/** 数组初始化：直接在槽位生成，跳过甩入动画 */
export const INIT_ANIM_OPTS = {
  ...SORT_ANIM_OPTS,
  sling: false,
}

/** 堆树节点质量（略轻，减轻极坐标弹簧拉扯时的惯性） */
export const HEAP_NODE_OPTS = {
  mass: 3,
}

/** 堆树径向弹簧死区半宽（px），比数组槽位更大以减轻震荡 */
const HEAP_DISTANCE_SOFT_ZONE = 10

/** 堆槽位挂载（与 SORT_ANIM_OPTS 一致，零长弹簧不渲染） */
export const HEAP_MOUNT_OPTS = {
  slingStiffness: SORT_ANIM_OPTS.slingStiffness,
  linkStiffness: SORT_ANIM_OPTS.linkStiffness,
  damping: SORT_ANIM_OPTS.damping,
  softZone: SORT_ANIM_OPTS.softZone,
  maxForce: SORT_ANIM_OPTS.maxForce,
}

/** 堆 / BST 中间下探步：走够 progressRatio 路径即切下一步（最终落槽仍用 animSlingToPoint 全到位） */
export const HEAP_DESCEND_OPTS = {
  stiffness: 1800,
  angleStiffness: 1600,
  distanceStiffness: 1300,
  angleDamping: 18,
  distanceDamping: 16,
  angleSoftZone: 0,
  distanceSoftZone: 3,
  maxForce: SORT_ANIM_OPTS.maxForce,
  angleMargin: 20,
  /** 起始→目标方向走够该比例（0.5 = 一半）即放开 */
  progressRatio: 0.5,
  angleSlack: 45,
  minDistanceRatio: 0.18,
  minDescentDyRatio: 0.12,
  timeout: 0,
  descent: true,
}

/** @deprecated 使用 HEAP_MOUNT_OPTS */
export const HEAP_ANIM_OPTS = {
  ...HEAP_MOUNT_OPTS,
  sling: false,
}

/** @deprecated 使用 HEAP_MOUNT_OPTS（sling: true） */
export const HEAP_BUILD_OPTS = {
  ...HEAP_MOUNT_OPTS,
  sling: true,
}

/** @deprecated 使用 HEAP_DESCEND_OPTS */
export const HEAP_SLING_OPTS = HEAP_DESCEND_OPTS
