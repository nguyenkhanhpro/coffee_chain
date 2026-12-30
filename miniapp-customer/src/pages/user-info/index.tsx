import React, { useEffect, useState } from 'react'
import { Page, useNavigate } from 'zmp-ui'
import { getUserInfo } from 'zmp-sdk'

import logo from '@/static/images/customer.png'
import '@/css/mam-extra.css'

export function useZaloUser() {
  const [user, setUser] = useState({ name: 'Khách hàng', avatar: logo })

  useEffect(() => {
    getUserInfo({})
      .then(({ userInfo }) => setUser({ name: userInfo.name || 'Khách hàng', avatar: userInfo.avatar || logo }))
      .catch(() => {
        // Người dùng chưa cấp quyền thì giữ thông tin mặc định
      })
  }, [])

  return user
}

export function UserInfoPage() {
  const navigate = useNavigate()
  const user = useZaloUser()

  return (
    <Page className="mam-orders">
      <header className="mam-top">
        <button aria-label="Quay lại" onClick={() => navigate(-1)}>
          ‹
        </button>
        <b>Hồ sơ của tôi</b>
      </header>
      <div className="mam-list">
        <img src={user.avatar} alt="Ảnh đại diện" style={{ width: 88, height: 88, borderRadius: '50%', alignSelf: 'center', background: '#fff' }} />
        <div className="mam-card">
          <b>{user.name}</b>
          <span>Tên Zalo</span>
        </div>
        <div className="mam-card">
          <b>Chưa cập nhật</b>
          <span>Số điện thoại</span>
        </div>
        <button className="mam-card" onClick={() => navigate('/address')}>
          <b>Địa chỉ giao hàng</b>
          <span>Thêm hoặc sửa địa chỉ</span>
        </button>
      </div>
    </Page>
  )
}