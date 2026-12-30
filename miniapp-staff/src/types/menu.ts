export type Category = {
  id: number
  name: string
}

export type Topping = {
  id: number
  name: string
  price: number
}

export type Product = {
  id: number
  name: string
  description: string
  price: number
  imageUrl: string
  toppings?: Topping[]
}

export type MenuItem = {
  category: Category
  products: Product[]
}
