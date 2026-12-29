import React, { useState } from 'react'
import { Page } from 'zmp-ui'

import { PageContainer } from '@/components'

function DonutChart() { return <svg viewBox="0 0 120 120" className="w-32 h-32"><circle cx="60" cy="60" r="42" fill="none" stroke="#F8B850" strokeWidth="18" strokeDasharray="150 264" transform="rotate(-90 60 60)" /><circle cx="60" cy="60" r="42" fill="none" stroke="#6E3216" strokeWidth="18" strokeDasharray="75 264" strokeDashoffset="-150" transform="rotate(-90 60 60)" /><circle cx="60" cy="60" r="42" fill="none" stroke="#E8E2D6" strokeWidth="18" strokeDasharray="39 264" strokeDashoffset="-225" transform="rotate(-90 60 60)" /><text x="60" y="64" textAnchor="middle" fontSize="14" fill="#52200A" fontWeight="700">12,85tr</text></svg> }
function LineChart() { return <svg viewBox="0 0 320 120" className="w-full h-32"><path d="M10 100 H310 M10 70 H310 M10 40 H310" stroke="#E8E2D6" /><path d="M10 92 C45 78 58 84 82 65 S125 74 150 52 S195 62 220 35 S270 48 310 18" fill="none" stroke="#6E3216" strokeWidth="4" strokeLinecap="round" /><path d="M10 92 C45 78 58 84 82 65 S125 74 150 52 S195 62 220 35 S270 48 310 18 V110 H10Z" fill="#F8B850" opacity=".18" /></svg> }
function BarChart() { return <svg viewBox="0 0 320 120" className="w-full h-32"><path d="M10 110 H310" stroke="#E8E2D6" />{[36, 64, 50, 88, 72, 104, 78].map((height, index) => <rect key={index} x={18 + index * 42} y={110 - height} width="24" height={height} rx="6" fill={index === 5 ? '#6E3216' : '#F8B850'} />)}</svg> }

export default function OwnerStatsPage() {
  const [period, setPeriod] = useState('Tuần')
  return <Page className="coffee-page"><PageContainer withBottomNav>
    <div className="coffee-gradient-header px-4 pt-5 pb-8"><div className="text-xs text-white/75">Tổng quan toàn chuỗi</div><div className="text-2xl font-bold mt-1">Thống kê doanh thu</div></div>
    <div className="px-4 pt-4 pb-5"><div className="flex gap-2 mb-4">{['Hôm nay', 'Tuần', 'Tháng'].map(item => <button key={item} onClick={() => setPeriod(item)} className={`px-4 py-2 rounded-full text-sm font-semibold ${period === item ? 'bg-primary text-white' : 'bg-background border border-border text-text-secondary'}`}>{item}</button>)}</div><div className="space-y-3"><div className="coffee-card p-4"><div className="font-bold">Doanh thu theo cơ cấu</div><div className="flex items-center gap-4 mt-3"><DonutChart /><div className="text-sm space-y-2"><div><span className="inline-block w-3 h-3 rounded-full bg-[#F8B850] mr-2" />Tây Hồ 57%</div><div><span className="inline-block w-3 h-3 rounded-full bg-primary mr-2" />Ba Đình 28%</div><div><span className="inline-block w-3 h-3 rounded-full bg-[#E8E2D6] mr-2" />Cầu Giấy 15%</div></div></div></div><div className="coffee-card p-4"><div className="flex justify-between"><div className="font-bold">Xu hướng doanh thu</div><span className="text-xs text-text-secondary">{period}</span></div><LineChart /></div><div className="coffee-card p-4"><div className="font-bold">Doanh thu theo ngày</div><BarChart /></div></div></div>
  </PageContainer></Page>
}
