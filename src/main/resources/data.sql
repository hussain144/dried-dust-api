INSERT INTO product (name, category, description, price, offer_price, weight, image_url, stock, badge)
SELECT 'Beetroot Powder', 'Fruit & vegetable', 'Earthy, naturally vibrant beetroot, gently dried and finely milled.', 349, 299, '100 g', 'https://images.unsplash.com/photo-1577003833619-76bbd7f82948?auto=format&fit=crop&w=800&q=85', 24, 'BESTSELLER'
WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = 'Beetroot Powder');
INSERT INTO product (name, category, description, price, offer_price, weight, image_url, stock, badge)
SELECT 'Moringa Leaf Powder', 'Herbal greens', 'A wonderfully green everyday blend made from carefully dried leaves.', 299, 249, '100 g', 'https://images.unsplash.com/photo-1515543904379-3d757afe72e4?auto=format&fit=crop&w=800&q=85', 31, 'DAILY RITUAL'
WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = 'Moringa Leaf Powder');
INSERT INTO product (name, category, description, price, offer_price, weight, image_url, stock, badge)
SELECT 'Rose Petal Powder', 'Flowers & botanicals', 'Fragrant rose petals transformed into a soft, delicate powder.', 399, 349, '100 g', 'https://images.unsplash.com/photo-1490750967868-88aa4486c946?auto=format&fit=crop&w=800&q=85', 16, 'SMALL BATCH'
WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = 'Rose Petal Powder');
INSERT INTO product (name, category, description, price, offer_price, weight, image_url, stock)
SELECT 'Amla Fruit Powder', 'Fruit & vegetable', 'Traditional amla, dried low and slow to preserve its bright character.', 329, NULL, '100 g', 'https://images.unsplash.com/photo-1547514701-42782101795e?auto=format&fit=crop&w=800&q=85', 20
WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = 'Amla Fruit Powder');
INSERT INTO product (name, category, description, price, offer_price, weight, image_url, stock)
SELECT 'Spinach Leaf Powder', 'Herbal greens', 'Pure leafy goodness, with nothing added and nothing taken away.', 279, 239, '100 g', 'https://images.unsplash.com/photo-1576045057995-568f588f82fb?auto=format&fit=crop&w=800&q=85', 18
WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = 'Spinach Leaf Powder');
INSERT INTO product (name, category, description, price, offer_price, weight, image_url, stock)
SELECT 'Hibiscus Flower Powder', 'Flowers & botanicals', 'A jewel-toned, tart botanical powder made from dried hibiscus.', 379, NULL, '100 g', 'https://images.unsplash.com/photo-1563241527-3004b7be0ffd?auto=format&fit=crop&w=800&q=85', 12
WHERE NOT EXISTS (SELECT 1 FROM product WHERE name = 'Hibiscus Flower Powder');
