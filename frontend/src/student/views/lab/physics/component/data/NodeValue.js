import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'

/**
 * NodeValue
 * —
 * 节点值组件。
 * 存储节点在堆中的值和数组下标，供渲染器显示。
 */
export class NodeValue extends Component {
  static updateStage = UpdateStage.COMPONENTS

  /** 节点值 */
  value
  /** 在堆数组中的下标 */
  index

  /**
   * @param {number} value
   * @param {number} index
   */
  constructor(value, index) {
    super()
    this.value = value
    this.index = index
  }

  update(currentTime, deltaTime) {}
}
