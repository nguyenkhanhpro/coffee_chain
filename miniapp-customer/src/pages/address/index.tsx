import React, { useState } from 'react'
import { Icon, Page, Sheet, useNavigate } from 'zmp-ui'

import { PageContainer } from '@/components'
import { Portal } from '@/components/portal'
import logo from '@/static/images/customer.png'
import '@/css/mam-extra.css'
import './address.css'

type Address = { id: number; label: string; detail: string }
const EMPTY: Address = { id: 0, label: '', detail: '' }

// Dữ liệu tạm trong bộ nhớ, thay bằng API /api/me/addresses
export default function AddressPage() {
  const navigate = useNavigate()
  const [list, setList] = useState<Address[]>([
    { id: 1, label: 'Nhà', detail: 'Số nhà, đường, phường' },
    { id: 2, label: 'Công ty', detail: 'Số nhà, đường, phường' },
  ])
  const [defaultId, setDefaultId] = useState(1)
  const [form, setForm] = useState<Address | null>(null)
  const valid = !!form?.label.trim() && !!form?.detail.trim()

  const save = () => {
    if (!form || !valid) return
    setList((l) => (form.id ? l.map((a) => (a.id === form.id ? form : a)) : [...l, { ...form, id: Date.now() }]))
    setForm(null)
  }

  return (
    <Page className="mam-orders">
      <PageContainer withBottomNav noInsetTop>
        <header className="mam-top">
          <button aria-label="Quay lại" onClick={() => navigate(-1)}>
            ‹
          </button>
          <b>Địa chỉ giao</b>
        </header>

        <div className="mam-list mam-fill">
          {list.map((a) => (
            <div key={a.id} className={a.id === defaultId ? 'mam-address on' : 'mam-address'}>
              <button className="mam-address-main" onClick={() => setDefaultId(a.id)}>
                <i>
                  <Icon icon="zi-location-solid" size={22} />
                </i>
                <span>
                  <b>
                    {a.label}
                    {a.id === defaultId && <em>Mặc định</em>}
                  </b>
                  <small>{a.detail}</small>
                </span>
              </button>
              <button className="mam-edit" onClick={() => setForm(a)}>
                Sửa
              </button>
            </div>
          ))}
          <div className="mam-info">
            <img src={logo} alt="" />
            <b>Giao tận nơi từ Mầm Cà Phê</b>
            <span>Phí giao tính theo khoảng cách từ chi nhánh bạn chọn. Voucher chỉ áp dụng cho tiền món.</span>
          </div>

          <button className="mam-primary mam-bottom" onClick={() => setForm(EMPTY)}>
            + Thêm địa chỉ
          </button>
        </div>

        <Portal>
          <Sheet autoHeight visible={!!form} onClose={() => setForm(null)}>
            {form && (
              <div className="mam-list mam-form">
                <h3>{form.id ? 'Sửa địa chỉ' : 'Thêm địa chỉ'}</h3>
                <label>
                  Tên gợi nhớ
                  <input value={form.label} placeholder="Nhà, Công ty" onChange={(e) => setForm({ ...form, label: e.target.value })} />
                </label>
                <label>
                  Địa chỉ
                  <input value={form.detail} placeholder="Số nhà, đường, phường" onChange={(e) => setForm({ ...form, detail: e.target.value })} />
                </label>
                <button className="mam-primary" disabled={!valid} onClick={save}>
                  Lưu địa chỉ
                </button>
                {!!form.id && form.id !== defaultId && (
                  <button
                    className="mam-delete"
                    onClick={() => {
                      setList((l) => l.filter((a) => a.id !== form.id))
                      setForm(null)
                    }}
                  >
                    Xóa địa chỉ này
                  </button>
                )}
              </div>
            )}
          </Sheet>
        </Portal>
      </PageContainer>
    </Page>
  )
}