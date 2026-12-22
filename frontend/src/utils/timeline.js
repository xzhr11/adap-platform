/**
 * 视频抽帧的风险时间轴配置。
 * 检测中心与检测详情页共用，避免两处各写一份 ECharts 配置。
 *
 * @param {Array} frames 后端返回的逐帧结果：[{ timeMs, maxScore, riskLevel }]
 */
export function riskTimelineOption(frames = []) {
  const scores = frames.map((f) => Number(f.maxScore || 0))
  const times = frames.map((f) => (f.timeMs / 1000).toFixed(1))
  let peak = 0
  scores.forEach((s, i) => {
    if (s > scores[peak]) peak = i
  })

  return {
    grid: { left: 42, right: 24, top: 26, bottom: 26 },
    tooltip: { trigger: 'axis', valueFormatter: (v) => v + ' 分' },
    xAxis: {
      type: 'category',
      data: times,
      boundaryGap: false,
      axisLabel: { formatter: (v) => v + 's', color: '#8b949e', fontSize: 11 },
      axisLine: { lineStyle: { color: '#e5e8eb' } }
    },
    yAxis: {
      type: 'value',
      min: 0,
      max: 100,
      axisLabel: { color: '#8b949e', fontSize: 11 },
      splitLine: { lineStyle: { color: '#f0f2f4' } }
    },
    series: [
      {
        type: 'line',
        smooth: true,
        symbolSize: 6,
        data: scores,
        itemStyle: { color: '#1f6f6b' },
        lineStyle: { color: '#1f6f6b', width: 2 },
        areaStyle: { color: 'rgba(31, 111, 107, 0.10)' },
        markLine: {
          silent: true,
          symbol: 'none',
          lineStyle: { type: 'dashed', width: 1 },
          // 阈值线本身不写字，避免贴边被裁切；阈值说明放在卡片标题的说明文字里
          label: { show: false },
          data: [
            { yAxis: 85, lineStyle: { color: 'rgba(192, 66, 66, 0.55)' }, label: { formatter: '高风险 85' } },
            { yAxis: 60, lineStyle: { color: 'rgba(199, 141, 47, 0.55)' }, label: { formatter: '中风险 60' } }
          ]
        },
        markPoint: scores.length
          ? {
              symbolSize: 44,
              itemStyle: { color: '#b23b3b' },
              label: { color: '#fff', fontSize: 10, formatter: '最高' },
              data: [{ coord: [peak, scores[peak]], value: scores[peak] }]
            }
          : undefined
      }
    ]
  }
}
