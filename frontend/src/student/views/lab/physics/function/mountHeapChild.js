import {Node} from '../../prefabs/node.js'

/** @typedef {import('../object/GameObject.js').GameObject} GameObject */
/** @typedef {import('../../prefabs/link.js').Link} PolarSpringLink */

/** @deprecated 请使用 parent.animSlingToChild(child, side) */
export function animSlingToChild(parent, child, side) {
  if (!(parent instanceof Node)) {
    throw new TypeError('animSlingToChild: parent 须为 Node 实例')
  }
  return parent.animSlingToChild(child, side)
}

/** @deprecated 请使用 parent.animMountLeftChild(child, options) */
export function animMountLeftChild(parent, child, options) {
  if (!(parent instanceof Node)) {
    throw new TypeError('animMountLeftChild: parent 须为 Node 实例')
  }
  return parent.animMountLeftChild(child, options)
}

/** @deprecated 请使用 parent.animMountRightChild(child, options) */
export function animMountRightChild(parent, child, options) {
  if (!(parent instanceof Node)) {
    throw new TypeError('animMountRightChild: parent 须为 Node 实例')
  }
  return parent.animMountRightChild(child, options)
}
