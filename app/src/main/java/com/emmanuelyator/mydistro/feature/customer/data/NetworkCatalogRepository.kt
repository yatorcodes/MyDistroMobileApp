package com.emmanuelyator.mydistro.feature.customer.data

import com.emmanuelyator.mydistro.BuildConfig
import com.emmanuelyator.mydistro.core.model.CategoryGroup
import com.emmanuelyator.mydistro.core.model.Product
import com.emmanuelyator.mydistro.feature.customer.domain.CatalogRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Shows the distributor catalogue, including rows with no sellable stock.
 * When a warehouse offer exists for that product, the card uses the offer id
 * so checkout reserves that stock.
 */
@Singleton
class NetworkCatalogRepository @Inject constructor(
    private val api: CustomerApiService
) : CatalogRepository {

    private val products = MutableStateFlow<List<Product>>(emptyList())
    private val groups = MutableStateFlow<List<CategoryGroup>>(emptyList())

    override fun observeGroups(): Flow<List<CategoryGroup>> = groups

    override fun observeProducts(categoryId: String?, query: String): Flow<List<Product>> =
        products.map { all ->
            all.filter { product ->
                val categoryOk = categoryId.isNullOrBlank() || product.categoryId == categoryId
                val queryOk = query.isBlank() ||
                    product.name.contains(query, ignoreCase = true) ||
                    product.brand.contains(query, ignoreCase = true)
                categoryOk && queryOk
            }
        }

    override suspend fun refresh() {
        val listingsResponse = api.getResellerListings(availableOnly = false, size = 100)
        if (!listingsResponse.isSuccessful) {
            error("Products failed: ${listingsResponse.code()}")
        }
        val offers = api.getProducts(size = 100).let { response ->
            if (response.isSuccessful) response.body()?.content.orEmpty() else emptyList()
        }
        val mapped = listingsResponse.body()?.content.orEmpty().map { listing ->
            val offer = offers.firstOrNull { offer ->
                offer.sourceStockItemId == listing.manufacturerProductId &&
                    offer.organizationId == listing.distributorOrganizationId &&
                    (offer.availableQuantity ?: 0) > 0
            }
            listing.toProduct(offer)
        }
        products.value = mapped
        groups.value = MockCatalogData.groups
    }

    private fun ResellerListingDto.toProduct(offer: ProductDto?): Product {
        val price = offer?.unitPrice?.toInt() ?: retailPrice?.toInt() ?: 0
        val categoryName = catalogueLeafId(category, productName)
        val image = imageUrl?.let { url ->
            when {
                url.startsWith("http") -> url
                url.startsWith("/") -> BuildConfig.BASE_URL.trimEnd('/') + url
                else -> BuildConfig.BASE_URL.trimEnd('/') + "/" + url
            }
        }
        val sellable = (offer?.availableQuantity ?: 0) > 0
        return Product(
            id = if (sellable) offer?.id.orEmpty() else manufacturerProductId?.takeIf { it.isNotBlank() } ?: id,
            name = productName?.takeIf { it.isNotBlank() } ?: offer?.name ?: "Product",
            brand = brand.orEmpty().ifBlank { "—" },
            categoryId = categoryName,
            unitLabel = unit.orEmpty().ifBlank { offer?.unit ?: "unit" },
            priceKes = price,
            imageGallery = listOfNotNull(image),
            inStock = sellable,
            organizationId = distributorOrganizationId ?: offer?.organizationId.orEmpty()
        )
    }

    companion object {
        /** Maps a distributor catalogue category onto the shelves the app was built with. */
        fun catalogueLeafId(category: String?, productName: String?): String {
            val text = "${category.orEmpty()} ${productName.orEmpty()}".lowercase()
            return when {
                "cement" in text -> "cat-cement"
                "steel" in text || "mabati" in text || "rod" in text -> "cat-steel"
                "paint" in text || "emulsion" in text || "gloss" in text -> "cat-paint"
                "maize" in text -> "cat-maize"
                "rice" in text -> "cat-rice"
                "flour" in text -> "cat-flour"
                "palm" in text || "kimbo" in text || "fat" in text -> "cat-palm-oil"
                "oil" in text || "fresh fri" in text -> "cat-veg-oil"
                "dish" in text || "vim" in text -> "cat-dish"
                "bath" in text || "geisha" in text -> "cat-bath"
                "laundry" in text || "omo" in text || "sunlight" in text || "soap" in text || "powder" in text -> "cat-laundry"
                else -> "cat-steel"
            }
        }
    }
}
